"""Compatibility package for the recovered Vera cognitive core.

This directory holds recovered files byte-for-byte. The only files added here
are package markers: the archive was pasted as loose module paths with no
package structure, so `core.learning.coordinator` could not be imported at all.

Nothing in this tree is imported by `vera_bishop`. It is a quarantine, proven
by `vera_bishop/tools/recovery_smoke.py`.
"""
