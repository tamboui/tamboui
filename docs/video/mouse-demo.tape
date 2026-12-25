Source shared_.tape

# Setup
Hide
Type jbang mouse-demo
Enter
Sleep 3
Show

# Recording
# Driven entirely by real scripted mouse events (the new tape mouse commands).
# The first event hands control over from the demo's attract loop.
Sleep 800ms

# Right / middle presses glow their tiles
RightClick 30 18
Sleep 600ms
MiddleClick 90 18
Sleep 600ms

# Scroll at two positions to leave cyan marks and light the SCROLL tile
MouseMove 60 22
Sleep 500ms
ScrollDown 3 60 22
Sleep 400ms
ScrollUp 2 65 24
Sleep 600ms

# Hold the readout after a tap, then move to the next cell
Click 20 30
Sleep 800ms
Click 21 30
Sleep 600ms

# Drag draws a stroke across the canvas
Drag 15 32 105 14
Sleep 120ms
Screenshot screenshots/mouse-demo.svg
Sleep 800ms

Type "q"
