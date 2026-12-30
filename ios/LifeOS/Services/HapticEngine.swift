import Foundation
import UIKit
import CoreHaptics

enum HapticStyle {
    case light
    case medium
    case heavy
    case rigid
    case selection
    case success
    case warning
    case error
}

@MainActor
final class HapticEngine {
    static let shared = HapticEngine()
    var enabled: Bool = true

    private var chEngine: CHHapticEngine?

    private init() {
        prepareCoreHaptics()
    }

    private func prepareCoreHaptics() {
        guard CHHapticEngine.capabilitiesForHardware().supportsHaptics else { return }
        do {
            chEngine = try CHHapticEngine()
            chEngine?.isAutoShutdownEnabled = true
            try chEngine?.start()
        } catch {
            chEngine = nil
        }
    }

    func play(_ style: HapticStyle) {
        guard enabled else { return }

        switch style {
        case .light:
            let g = UIImpactFeedbackGenerator(style: .light)
            g.prepare()
            g.impactOccurred(intensity: 0.9)
        case .medium:
            let g = UIImpactFeedbackGenerator(style: .medium)
            g.prepare()
            g.impactOccurred(intensity: 1.0)
        case .heavy:
            let g = UIImpactFeedbackGenerator(style: .heavy)
            g.prepare()
            g.impactOccurred(intensity: 1.0)
            playCustomPulse(intensity: 1.0, sharpness: 0.85, duration: 0.045)
        case .rigid:
            let g = UIImpactFeedbackGenerator(style: .rigid)
            g.prepare()
            g.impactOccurred(intensity: 1.0)
        case .selection:
            let g = UISelectionFeedbackGenerator()
            g.prepare()
            g.selectionChanged()
        case .success:
            let g = UINotificationFeedbackGenerator()
            g.prepare()
            g.notificationOccurred(.success)
            playDoubleSuccessPulse()
        case .warning:
            let g = UINotificationFeedbackGenerator()
            g.prepare()
            g.notificationOccurred(.warning)
        case .error:
            let g = UINotificationFeedbackGenerator()
            g.prepare()
            g.notificationOccurred(.error)
            playErrorTriplePulse()
        }
    }

    private func playCustomPulse(intensity: Float, sharpness: Float, duration: TimeInterval) {
        guard CHHapticEngine.capabilitiesForHardware().supportsHaptics else { return }
        do {
            if chEngine == nil { prepareCoreHaptics() }
            try chEngine?.start()
            let event = CHHapticEvent(
                eventType: .hapticTransient,
                parameters: [
                    CHHapticEventParameter(parameterID: .hapticIntensity, value: intensity),
                    CHHapticEventParameter(parameterID: .hapticSharpness, value: sharpness)
                ],
                relativeTime: 0,
                duration: duration
            )
            let pattern = try CHHapticPattern(events: [event], parameters: [])
            let player = try chEngine?.makePlayer(with: pattern)
            try player?.start(atTime: 0)
        } catch {}
    }

    private func playDoubleSuccessPulse() {
        guard CHHapticEngine.capabilitiesForHardware().supportsHaptics else { return }
        do {
            if chEngine == nil { prepareCoreHaptics() }
            try chEngine?.start()
            let e1 = CHHapticEvent(
                eventType: .hapticTransient,
                parameters: [
                    CHHapticEventParameter(parameterID: .hapticIntensity, value: 0.85),
                    CHHapticEventParameter(parameterID: .hapticSharpness, value: 0.7)
                ],
                relativeTime: 0.0
            )
            let e2 = CHHapticEvent(
                eventType: .hapticTransient,
                parameters: [
                    CHHapticEventParameter(parameterID: .hapticIntensity, value: 1.0),
                    CHHapticEventParameter(parameterID: .hapticSharpness, value: 0.95)
                ],
                relativeTime: 0.08
            )
            let pattern = try CHHapticPattern(events: [e1, e2], parameters: [])
            let player = try chEngine?.makePlayer(with: pattern)
            try player?.start(atTime: 0)
        } catch {}
    }

    private func playErrorTriplePulse() {
        guard CHHapticEngine.capabilitiesForHardware().supportsHaptics else { return }
        do {
            if chEngine == nil { prepareCoreHaptics() }
            try chEngine?.start()
            let times: [TimeInterval] = [0.0, 0.07, 0.14]
            let events = times.map { t in
                CHHapticEvent(
                    eventType: .hapticTransient,
                    parameters: [
                        CHHapticEventParameter(parameterID: .hapticIntensity, value: 1.0),
                        CHHapticEventParameter(parameterID: .hapticSharpness, value: 0.9)
                    ],
                    relativeTime: t
                )
            }
            let pattern = try CHHapticPattern(events: events, parameters: [])
            let player = try chEngine?.makePlayer(with: pattern)
            try player?.start(atTime: 0)
        } catch {}
    }
}
