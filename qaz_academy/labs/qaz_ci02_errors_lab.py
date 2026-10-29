"""CI-02 lab: specific failures and explicit boundary validation."""
def parse_port(text):
    try:
        port = int(text)
    except (ValueError, TypeError) as exc:
        raise ValueError("port must be a decimal integer") from exc
    if not 1 <= port <= 65535:
        raise ValueError("port must be between 1 and 65535")
    return port

if __name__ == "__main__":
    for text in ("443", "bad", "70000"):
        try:
            print(text, "->", parse_port(text))
        except ValueError as exc:
            print(text, "-> invalid:", exc)
