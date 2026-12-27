"""Where on the screen the view with this text is: find.py <text> < the xml of uiautomator. Fails when there is none."""
import re, sys
import xml.etree.ElementTree as tree

text = sys.stdin.read()
try:
    views = tree.fromstring(text[text.index("<?xml"):]).iter("node")
except (ValueError, tree.ParseError):
    sys.exit(1)
for view in views:
    if view.get("text", "").strip().lower() == sys.argv[1].lower() or view.get("content-desc", "").strip().lower() == sys.argv[1].lower():
        left, top, right, bottom = map(int, re.findall(r"-?\d+", view.get("bounds")))
        if right > left and bottom > top:
            print((left + right) // 2, (top + bottom) // 2)
            sys.exit(0)
sys.exit(1)
