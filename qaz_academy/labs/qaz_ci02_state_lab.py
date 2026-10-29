"""CI-02 lab: an explicit finite-state workflow."""
ALLOWED = {
    "queued": {"start": "running", "cancel": "cancelled"},
    "running": {"complete": "completed", "fail": "failed", "cancel": "cancelled"},
    "completed": {}, "failed": {}, "cancelled": {},
}

def transition(state, event):
    try:
        return ALLOWED[state][event]
    except KeyError as exc:
        raise ValueError(f"illegal transition: {state!r} + {event!r}") from exc

if __name__ == "__main__":
    state = "queued"
    for event in ("start", "complete"):
        state = transition(state, event)
        print(state)
