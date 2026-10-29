"""CI-02 lab: deterministic unit tests, no network needed."""
import unittest

def clamp(value, low, high):
    if low > high:
        raise ValueError("low must be <= high")
    return max(low, min(value, high))

class ClampTests(unittest.TestCase):
    def test_middle(self): self.assertEqual(clamp(3, 0, 5), 3)
    def test_below(self): self.assertEqual(clamp(-1, 0, 5), 0)
    def test_above(self): self.assertEqual(clamp(9, 0, 5), 5)
    def test_bad_bounds(self):
        with self.assertRaises(ValueError): clamp(1, 5, 0)

if __name__ == "__main__":
    unittest.main(verbosity=2)
