"""CI-02 lab: explicit queue signaling and deterministic thread completion."""
from queue import Queue
from threading import Thread

STOP = object()
def worker(inbox, results):
    while True:
        message = inbox.get()
        try:
            if message is STOP:
                return
            results.put((message, message * message))
        finally:
            inbox.task_done()

if __name__ == "__main__":
    inbox, results = Queue(), Queue()
    thread = Thread(target=worker, args=(inbox, results))
    thread.start()
    for number in (2, 3, 4): inbox.put(number)
    inbox.put(STOP)
    inbox.join()
    thread.join(timeout=2)
    if thread.is_alive(): raise TimeoutError("worker did not stop")
    output = []
    while not results.empty(): output.append(results.get())
    print(sorted(output))
