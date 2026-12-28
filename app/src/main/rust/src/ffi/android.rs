#[cfg(feature = "android")]
use super::jvm::jni_throwing;
#[cfg(feature = "android")]
use crate::img::border::DetectBorder;
use crate::img::core::CustomPixel;
#[cfg(feature = "android")]
use crate::img::core::{ImageConsumer, Rgb565, Rgba8888, RgbaF16};
#[cfg(feature = "android")]
use crate::img::qr_code::QrCode;
#[cfg(feature = "android")]
use crate::img::webp::{decode_next_frame, get_image_info};
#[cfg(not(feature = "android"))]
use anyhow::Result;
#[cfg(feature = "android")]
use anyhow::{Ok, Result, anyhow};
#[cfg(feature = "android")]
use image::ImageBuffer;
#[cfg(feature = "android")]
use jni::JNIEnv;
#[cfg(feature = "android")]
use jni::objects::JClass;
#[cfg(feature = "android")]
use jni::sys::{jboolean, jint, jintArray, jlong, jobject};
#[cfg(feature = "android")]
use jni_fn::jni_fn;
#[cfg(feature = "android")]
use libwebp_sys::WebPAnimDecoder;
#[cfg(feature = "android")]
use ndk::bitmap::{Bitmap, BitmapFormat};
use std::ptr::copy_nonoverlapping;
#[cfg(feature = "android")]
use std::ptr::slice_from_raw_parts;
#[cfg(feature = "android")]
use std::ptr::slice_from_raw_parts_mut;

#[cfg(feature = "android")]
#[jni_fn("com.hippo.ehviewer.image.ImageKt")]
pub fn detectBorder(mut env: JNIEnv, _class: JClass, object: jobject) -> jintArray {
    jni_throwing(&mut env, |env| {
        let slice = use_bitmap_content(env, object, DetectBorder)?;
        let array = env.new_int_array(4)?;
        env.set_int_array_region(&array, 0, &slice)?;
        Ok(array.into_raw())
    })
}

#[cfg(feature = "android")]
#[jni_fn("com.hippo.ehviewer.image.ImageKt")]
pub fn hasQrCode(mut env: JNIEnv, _class: JClass, object: jobject) -> jboolean {
    jni_throwing(&mut env, |env| {
        Ok(use_bitmap_content(env, object, QrCode)? as jboolean)
    })
}

#[cfg(feature = "android")]
#[jni_fn("com.hippo.ehviewer.coil.AnimatedWebPDrawableKt")]
pub fn nativeDecodeNextFrame(
    mut env: JNIEnv,
    _: JClass,
    decoder: jlong,
    reset: jboolean,
    bitmap: jobject,
) -> jint {
    jni_throwing(&mut env, |env| {
        let dec = decoder as *mut WebPAnimDecoder;
        let (buf, timestamp) = unsafe { decode_next_frame(dec, reset != 0) };
        if !buf.is_null() {
            let info = unsafe { get_image_info(dec) };
            let width = info.canvas_width;
            let height = info.canvas_height;
            if width == 0 || height == 0 {
                return Err(anyhow!("Invalid WebP canvas dimensions"));
            }
            let handle = unsafe { Bitmap::from_jni(env.get_raw(), bitmap) };
            let bitmap_info = handle.info()?;
            if bitmap_info.format() != BitmapFormat::RGBA_8888
                || bitmap_info.width() != width
                || bitmap_info.height() != height
            {
                return Err(anyhow!("Bitmap does not match WebP canvas"));
            }
            let stride_bytes = bitmap_info.stride() as usize;
            let row_bytes = (width as usize)
                .checked_mul(4)
                .ok_or_else(|| anyhow!("Bitmap row size overflow"))?;
            let source_len = row_bytes
                .checked_mul(height as usize)
                .ok_or_else(|| anyhow!("Bitmap buffer size overflow"))?;
            let destination_len = stride_bytes
                .checked_mul(height as usize)
                .ok_or_else(|| anyhow!("Bitmap buffer size overflow"))?;
            let dst = handle.lock_pixels()? as *mut u8;
            let result = unsafe {
                let source = std::slice::from_raw_parts(buf, source_len);
                let destination = &mut *slice_from_raw_parts_mut(dst, destination_len);
                copy_rgba8888_rows(source, destination, width, height, stride_bytes)
            };
            handle.unlock_pixels()?;
            result?;
        }
        Ok(timestamp)
    })
}

fn bitmap_pixel_bytes<P: CustomPixel>() -> usize {
    P::CHANNEL_COUNT as usize * std::mem::size_of::<P::Subpixel>()
}

fn copy_bitmap_pixels<P: CustomPixel>(
    ptr: *const u8,
    w: u32,
    h: u32,
    stride_bytes: usize,
) -> Result<Vec<P::Subpixel>> {
    let row_elements = (w as usize)
        .checked_mul(P::CHANNEL_COUNT as usize)
        .ok_or_else(|| anyhow::anyhow!("Bitmap row size overflow"))?;
    let row_bytes = (w as usize)
        .checked_mul(bitmap_pixel_bytes::<P>())
        .ok_or_else(|| anyhow::anyhow!("Bitmap row size overflow"))?;
    if stride_bytes < row_bytes {
        return Err(anyhow::anyhow!(
            "Bitmap stride is smaller than its pixel row"
        ));
    }
    let pixel_count = row_elements
        .checked_mul(h as usize)
        .ok_or_else(|| anyhow::anyhow!("Bitmap pixel count overflow"))?;
    if h > 0 {
        (h as usize - 1)
            .checked_mul(stride_bytes)
            .and_then(|offset| offset.checked_add(row_bytes))
            .ok_or_else(|| anyhow::anyhow!("Bitmap buffer size overflow"))?;
    }

    let mut pixels: Vec<P::Subpixel> = Vec::with_capacity(pixel_count);
    if pixel_count == 0 {
        return Ok(pixels);
    }
    unsafe {
        pixels.set_len(pixel_count);
        let destination = pixels.as_mut_ptr().cast::<u8>();
        for row in 0..h as usize {
            copy_nonoverlapping(
                ptr.add(row * stride_bytes),
                destination.add(row * row_bytes),
                row_bytes,
            );
        }
    }
    Ok(pixels)
}

fn copy_rgba8888_rows(
    source: &[u8],
    destination: &mut [u8],
    width: u32,
    height: u32,
    stride_bytes: usize,
) -> Result<()> {
    let row_bytes = (width as usize)
        .checked_mul(4)
        .ok_or_else(|| anyhow::anyhow!("Bitmap row size overflow"))?;
    if stride_bytes < row_bytes {
        return Err(anyhow::anyhow!(
            "Bitmap stride is smaller than its pixel row"
        ));
    }
    let source_len = row_bytes
        .checked_mul(height as usize)
        .ok_or_else(|| anyhow::anyhow!("Bitmap buffer size overflow"))?;
    let destination_len = if height == 0 {
        0
    } else {
        (height as usize - 1)
            .checked_mul(stride_bytes)
            .and_then(|offset| offset.checked_add(row_bytes))
            .ok_or_else(|| anyhow::anyhow!("Bitmap buffer size overflow"))?
    };
    if source.len() < source_len {
        return Err(anyhow::anyhow!("WebP frame buffer is too small"));
    }
    if destination.len() < destination_len {
        return Err(anyhow::anyhow!("Bitmap buffer is too small"));
    }
    for row in 0..height as usize {
        let source_start = row * row_bytes;
        let destination_start = row * stride_bytes;
        destination[destination_start..destination_start + row_bytes]
            .copy_from_slice(&source[source_start..source_start + row_bytes]);
    }
    Ok(())
}

#[cfg(feature = "android")]
fn apply_bitmap_pixels<P: CustomPixel, R, F: ImageConsumer<R>>(
    ptr: *const u8,
    w: u32,
    h: u32,
    stride_bytes: usize,
    f: F,
) -> Result<R> {
    let row_bytes = (w as usize)
        .checked_mul(bitmap_pixel_bytes::<P>())
        .ok_or_else(|| anyhow!("Bitmap row size overflow"))?;
    if stride_bytes == row_bytes {
        let sample_count = (w as usize)
            .checked_mul(h as usize)
            .and_then(|pixels| pixels.checked_mul(P::CHANNEL_COUNT as usize))
            .ok_or_else(|| anyhow!("Bitmap pixel count overflow"))?;
        let pixels: &[P::Subpixel] = if sample_count == 0 {
            &[]
        } else {
            // A matching stride means the locked bitmap rows are tightly packed.
            unsafe { &*slice_from_raw_parts(ptr.cast::<P::Subpixel>(), sample_count) }
        };
        let image: ImageBuffer<P, &[P::Subpixel]> = ImageBuffer::from_raw(w, h, pixels)
            .ok_or_else(|| anyhow!("Invalid bitmap dimensions"))?;
        return f.apply(&image);
    }

    let pixels = copy_bitmap_pixels::<P>(ptr, w, h, stride_bytes)?;
    let image: ImageBuffer<P, &[P::Subpixel]> = ImageBuffer::from_raw(w, h, pixels.as_slice())
        .ok_or_else(|| anyhow!("Invalid bitmap dimensions"))?;
    f.apply(&image)
}

#[cfg(feature = "android")]
pub fn use_bitmap_content<R, F: ImageConsumer<R>>(
    env: &mut JNIEnv,
    bitmap: jobject,
    f: F,
) -> Result<R> {
    // SAFETY: kotlin caller must ensure bitmap is valid.
    let handle = unsafe { Bitmap::from_jni(env.get_raw(), bitmap) };

    let info = handle.info()?;
    let (w, h, stride, format) = (
        info.width(),
        info.height(),
        info.stride() as usize,
        info.format(),
    );
    let p = handle.lock_pixels()? as *const u8;
    let result = match format {
        BitmapFormat::RGBA_8888 => apply_bitmap_pixels::<Rgba8888, _, _>(p, w, h, stride, f),
        BitmapFormat::RGB_565 => apply_bitmap_pixels::<Rgb565, _, _>(p, w, h, stride, f),
        BitmapFormat::RGBA_F16 => apply_bitmap_pixels::<RgbaF16, _, _>(p, w, h, stride, f),
        _ => Err(anyhow!("Unsupported bitmap format")),
    };
    handle.unlock_pixels()?;
    result
}

#[cfg(test)]
mod tests {
    use super::{bitmap_pixel_bytes, copy_bitmap_pixels, copy_rgba8888_rows};
    use crate::img::core::{Rgb565, Rgba8888, RgbaF16};

    #[test]
    fn bitmap_pixel_sizes_match_android_formats() {
        assert_eq!(bitmap_pixel_bytes::<Rgb565>(), 2);
        assert_eq!(bitmap_pixel_bytes::<Rgba8888>(), 4);
        assert_eq!(bitmap_pixel_bytes::<RgbaF16>(), 8);
    }

    #[test]
    fn copies_rgba8888_rows_using_byte_stride() {
        let source = [
            1, 2, 3, 4, 5, 6, 7, 8, 0xee, 0xee, 0xee, 0xee, 11, 12, 13, 14, 15, 16, 17, 18,
        ];
        let pixels = copy_bitmap_pixels::<Rgba8888>(source.as_ptr(), 2, 2, 12).unwrap();
        assert_eq!(
            pixels,
            [1, 2, 3, 4, 5, 6, 7, 8, 11, 12, 13, 14, 15, 16, 17, 18]
        );
    }

    #[test]
    fn writes_rgba8888_rows_using_byte_stride() {
        let source = [1, 2, 3, 4, 5, 6, 7, 8, 11, 12, 13, 14, 15, 16, 17, 18];
        let mut destination = [0xee; 24];
        copy_rgba8888_rows(&source, &mut destination, 2, 2, 12).unwrap();
        assert_eq!(
            destination,
            [
                1, 2, 3, 4, 5, 6, 7, 8, 0xee, 0xee, 0xee, 0xee, 11, 12, 13, 14, 15, 16, 17, 18,
                0xee, 0xee, 0xee, 0xee
            ]
        );
    }

    #[test]
    fn writes_rgba8888_rows_without_padding() {
        let source = [1, 2, 3, 4, 5, 6, 7, 8, 11, 12, 13, 14, 15, 16, 17, 18];
        let mut destination = [0xee; 16];
        copy_rgba8888_rows(&source, &mut destination, 2, 2, 8).unwrap();
        assert_eq!(destination, source);
    }

    #[test]
    fn rejects_rgba8888_output_stride_shorter_than_pixel_row() {
        let source = [1, 2, 3, 4, 5, 6, 7, 8];
        let mut destination = [0xee; 8];
        let error = copy_rgba8888_rows(&source, &mut destination, 2, 1, 7).unwrap_err();
        assert_eq!(
            error.to_string(),
            "Bitmap stride is smaller than its pixel row"
        );
    }

    #[test]
    fn copies_rgb565_rows_using_byte_stride() {
        let source = [0x0101u16, 0x0202, 0xeeee, 0xeeee, 0x0303, 0x0404];
        let pixels = copy_bitmap_pixels::<Rgb565>(source.as_ptr().cast(), 2, 2, 8).unwrap();
        assert_eq!(pixels, [0x0101, 0x0202, 0x0303, 0x0404]);
    }

    #[test]
    fn copies_rgba_f16_rows_using_byte_stride() {
        let source = [
            0x0101010101010101u64,
            0x0202020202020202,
            0xeeeeeeeeeeeeeeee,
            0x0303030303030303,
            0x0404040404040404,
            0xeeeeeeeeeeeeeeee,
        ];
        let pixels = copy_bitmap_pixels::<RgbaF16>(source.as_ptr().cast(), 2, 2, 24).unwrap();
        assert_eq!(
            pixels,
            [
                0x0101010101010101,
                0x0202020202020202,
                0x0303030303030303,
                0x0404040404040404,
            ]
        );
    }

    #[test]
    fn rejects_stride_shorter_than_pixel_row() {
        let source = [0x0101u16, 0x0202];
        let error = copy_bitmap_pixels::<Rgb565>(source.as_ptr().cast(), 2, 1, 3).unwrap_err();
        assert_eq!(
            error.to_string(),
            "Bitmap stride is smaller than its pixel row"
        );
    }
}
