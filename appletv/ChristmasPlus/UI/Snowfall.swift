import SwiftUI

/// Gentle falling snow drawn on one Canvas, matching the Fire TV app.
struct Snowfall: View {
    private struct Flake {
        let x0, y0, speed, radius, sway, swayFreq, phase, alpha: Double
    }

    private let flakes: [Flake] = {
        var rng = SeededRandom(seed: 25)
        return (0..<40).map { _ in
            Flake(x0: rng.next(), y0: rng.next() * 1.1,
                  speed: 0.025 + rng.next() * 0.05,
                  radius: 2 + rng.next() * 4.4,
                  sway: 0.004 + rng.next() * 0.012,
                  swayFreq: 0.4 + rng.next() * 0.9,
                  phase: rng.next() * 6.28,
                  alpha: 0.12 + rng.next() * 0.33)
        }
    }()

    var body: some View {
        TimelineView(.animation) { context in
            let t = context.date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 10_000)
            Canvas { ctx, size in
                for f in flakes {
                    let y = (f.y0 + t * f.speed).truncatingRemainder(dividingBy: 1.1) - 0.05
                    var x = (f.x0 + sin(t * f.swayFreq + f.phase) * f.sway).truncatingRemainder(dividingBy: 1)
                    if x < 0 { x += 1 }
                    let rect = CGRect(x: x * size.width - f.radius, y: y * size.height - f.radius,
                                      width: f.radius * 2, height: f.radius * 2)
                    ctx.fill(Path(ellipseIn: rect), with: .color(.white.opacity(f.alpha)))
                }
            }
        }
    }
}

/// Small deterministic generator so the snow looks the same every launch.
private struct SeededRandom {
    private var state: UInt64
    init(seed: UInt64) { state = seed &* 6364136223846793005 &+ 1 }
    mutating func next() -> Double {
        state = state &* 6364136223846793005 &+ 1442695040888963407
        return Double(state >> 11) / Double(1 << 53)
    }
}
