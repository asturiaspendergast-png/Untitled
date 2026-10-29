"""CI-02 lab: normalize a small synthetic dataset."""
import json

def parse_records(text):
    raw = json.loads(text)
    if not isinstance(raw, list):
        raise ValueError("root must be a list")
    normalized = []
    seen = set()
    for i, record in enumerate(raw):
        if not isinstance(record, dict):
            raise ValueError(f"record {i} must be an object")
        key = record.get("id")
        if not isinstance(key, str) or not key.strip():
            raise ValueError(f"record {i} has invalid id")
        if key in seen:
            raise ValueError(f"duplicate id: {key}")
        score = record.get("score")
        if isinstance(score, bool) or not isinstance(score, int) or score < 0:
            raise ValueError(f"record {i} has invalid score")
        seen.add(key)
        normalized.append({"id": key.strip(), "score": score})
    return normalized

if __name__ == "__main__":
    data = '[{"id":"a1","score":4},{"id":"b2","score":7}]'
    print(parse_records(data))
