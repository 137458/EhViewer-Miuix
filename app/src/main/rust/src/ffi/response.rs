pub(super) fn response_body(buffer: &[u8]) -> std::result::Result<&str, std::str::Utf8Error> {
    std::str::from_utf8(buffer)
}

#[cfg(test)]
mod tests {
    use super::response_body;

    #[test]
    fn response_body_accepts_valid_utf8() {
        assert_eq!(response_body("gallery".as_bytes()).unwrap(), "gallery");
        assert_eq!(response_body("画廊".as_bytes()).unwrap(), "画廊");
    }

    #[test]
    fn response_body_rejects_invalid_utf8() {
        assert!(response_body(&[0xFF]).is_err());
        assert!(response_body(&[0xF0, 0x9F]).is_err());
    }
}
