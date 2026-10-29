"""CI-02 lab: explicit contract and problem decomposition. Safe local example."""
def normalize_scores(raw_scores):
    result = []
    for raw in raw_scores:
        if isinstance(raw, bool) or not isinstance(raw, int):
            raise TypeError("scores must be integers")
        if raw < 0:
            raise ValueError("scores cannot be negative")
        result.append(raw)
    return result

def summarize(scores):
    valid = normalize_scores(scores)
    return {"count": len(valid), "total": sum(valid), "maximum": max(valid) if valid else None}

if __name__ == "__main__":
    examples = [[3, 0, 7], [], [2, 5]]
    for example in examples:
        print(example, "->", summarize(example))
