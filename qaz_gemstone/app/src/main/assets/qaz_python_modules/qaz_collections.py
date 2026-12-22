"""QAZ Methodology `collections` module — histograms, chunking & dedupe."""

import collections


def counter(seq):
    return collections.Counter(seq)


def most_common(seq, n=3):
    return collections.most_common(collections.Counter(seq), n)


def dedupe(seq):
    seen = []
    for item in seq:
        if item not in seen:
            seen.append(item)
    return seen


def chunk(seq, size):
    step = max(1, int(size))
    out = []
    i = 0
    while i < len(seq):
        out.append(seq[i:i + step])
        i += step
    return out
