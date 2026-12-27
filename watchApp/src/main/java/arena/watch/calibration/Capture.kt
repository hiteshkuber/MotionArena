package arena.watch.calibration

import arena.*

/** Only the summary of the first stroke is sent. The return stroke must not cancel it. */
fun summarize(frames: List<Frame>): Sample {
    if (frames.isEmpty()) return Sample(Q(), V(), V(), V(), 0f, 0)
    val q0 = frames.first().pose
    var w = 0f
    var v = V()
    var accel = V()
    var noise = 0f
    var velocity = V()
    var impulse = V()
    var angle = V()
    var spin = V()
    var last = frames.first().ms
    var start = 0L
    var twist = 0L
    for (f in frames) {
        val k = if (q0.w * f.pose.w + (q0.v dot f.pose.v) < 0) -1f else 1f
        w += f.pose.w * k
        v += f.pose.v * k
        accel += f.accel
        noise += f.linear.length + f.gyro.length
        val dt = ((f.ms - last) * .001f).coerceIn(.005f, .06f)
        last = f.ms
        if (start == 0L && f.linear.length > .55f) start = f.ms
        if (twist == 0L && f.gyro.length > .4f) twist = f.ms
        if (start != 0L && f.ms - start < 360) {
            velocity += f.linear * dt
            if (velocity.length > impulse.length) impulse = velocity
        }
        if (twist != 0L && f.ms - twist < 500) {
            angle += f.pose.rotate(f.gyro) * dt
            if (angle.length > spin.length) spin = angle
        }
    }
    return Sample(
        Q(w, v).unit(),
        accel * (1f / frames.size),
        impulse,
        spin,
        noise / frames.size,
        frames.size,
    )
}
