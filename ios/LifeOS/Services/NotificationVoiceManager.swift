import Foundation
import UserNotifications
import AVFoundation
import Speech

@MainActor
final class NotificationVoiceManager: NSObject, ObservableObject {
    static let shared = NotificationVoiceManager()

    private let synthesizer = AVSpeechSynthesizer()
    private let speechRecognizer = SFSpeechRecognizer(locale: Locale.current)
    private var audioEngine: AVAudioEngine?
    private var recognitionTask: SFSpeechRecognitionTask?
    private var recognitionRequest: SFSpeechAudioBufferRecognitionRequest?

    @Published var isListening: Bool = false

    private override init() {
        super.init()
    }

    func requestPermissions() {
        UNUserNotificationCenter.current().requestAuthorization(options: [.alert, .sound, .badge]) { _, _ in }
    }

    func scheduleReminder(id: String, title: String, body: String, date: Date, speakAfter: Bool = false) {
        let content = UNMutableNotificationContent()
        content.title = title
        content.body = body
        content.sound = .default

        let comps = Calendar.current.dateComponents([.year, .month, .day, .hour, .minute], from: date)
        let trigger = UNCalendarNotificationTrigger(dateMatching: comps, repeats: false)
        let req = UNNotificationRequest(identifier: id, content: content, trigger: trigger)
        UNUserNotificationCenter.current().add(req)

        if speakAfter {
            speak("Scheduled reminder for \(title)")
        }
    }

    func postImmediateNotification(title: String, body: String, speakVoice: Bool) {
        let content = UNMutableNotificationContent()
        content.title = title
        content.body = body
        content.sound = .default

        let req = UNNotificationRequest(identifier: UUID().uuidString, content: content, trigger: nil)
        UNUserNotificationCenter.current().add(req)

        if speakVoice {
            speak("\(title). \(body)")
        }
    }

    func speak(_ text: String) {
        let clean = text
            .replacingOccurrences(of: "•", with: ". ")
            .replacingOccurrences(of: "\n", with: ". ")
            .replacingOccurrences(of: "₹", with: " rupees ")
            .trimmingCharacters(in: .whitespacesAndNewlines)
        guard !clean.isEmpty else { return }

        do {
            let session = AVAudioSession.sharedInstance()
            try session.setCategory(.playback, mode: .spokenAudio, options: [.duckOthers])
            try session.setActive(true)
        } catch {}

        if synthesizer.isSpeaking {
            synthesizer.stopSpeaking(at: .immediate)
        }
        let utterance = AVSpeechUtterance(string: String(clean.prefix(260)))
        utterance.rate = 0.48
        utterance.pitchMultiplier = 1.0
        synthesizer.speak(utterance)
    }

    func startListening(onResult: @escaping (String) -> Void, onError: @escaping (String) -> Void) {
        if isListening {
            stopListening()
            return
        }
        SFSpeechRecognizer.requestAuthorization { [weak self] status in
            Task { @MainActor [weak self] in
                guard let self else { return }
                guard status == .authorized else {
                    onError("Enable Speech Recognition in iOS Settings to use voice commands.")
                    return
                }
                self.beginAudioCapture(onResult: onResult, onError: onError)
            }
        }
    }

    private func beginAudioCapture(onResult: @escaping (String) -> Void, onError: @escaping (String) -> Void) {
        guard let speechRecognizer, speechRecognizer.isAvailable else {
            onError("Speech recognizer is currently unavailable.")
            return
        }

        let engine = AVAudioEngine()
        let request = SFSpeechAudioBufferRecognitionRequest()
        request.shouldReportPartialResults = false

        do {
            let session = AVAudioSession.sharedInstance()
            try session.setCategory(.record, mode: .measurement, options: .duckOthers)
            try session.setActive(true, options: .notifyOthersOnDeactivation)

            let inputNode = engine.inputNode
            let format = inputNode.outputFormat(forBus: 0)
            inputNode.installTap(onBus: 0, bufferSize: 1024, format: format) { buffer, _ in
                request.append(buffer)
            }

            engine.prepare()
            try engine.start()
            self.audioEngine = engine
            self.recognitionRequest = request
            self.isListening = true

            self.recognitionTask = speechRecognizer.recognitionTask(with: request) { [weak self] result, error in
                Task { @MainActor [weak self] in
                    guard let self else { return }
                    if let result, result.isFinal {
                        let spoken = result.bestTranscription.formattedString
                        self.stopListening()
                        onResult(spoken)
                    } else if error != nil {
                        self.stopListening()
                    }
                }
            }
        } catch {
            stopListening()
            onError("Microphone unavailable.")
        }
    }

    func stopListening() {
        audioEngine?.stop()
        audioEngine?.inputNode.removeTap(onBus: 0)
        recognitionRequest?.endAudio()
        recognitionTask?.cancel()
        audioEngine = nil
        recognitionRequest = nil
        recognitionTask = nil
        isListening = false
    }
}
