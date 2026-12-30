import SwiftUI

struct AssistantView: View {
    @ObservedObject var store: LifeOsStore
    @ObservedObject private var voiceMgr = NotificationVoiceManager.shared
    let tokens: LifeOsPaletteTokens

    @State private var input = ""

    var body: some View {
        VStack(spacing: 10) {
            ScrollView {
                LazyVStack(spacing: 10) {
                    ForEach(store.state.chatMessages) { msg in
                        HStack {
                            if msg.isUser { Spacer() }
                            VStack(alignment: msg.isUser ? .trailing : .leading, spacing: 4) {
                                Text(msg.text)
                                    .font(.subheadline)
                                    .foregroundStyle(msg.isUser ? .white : .primary)
                                Text(msg.timestamp)
                                    .font(.caption2)
                                    .foregroundStyle(msg.isUser ? .white.opacity(0.75) : .secondary)
                            }
                            .padding(12)
                            .background(
                                msg.isUser
                                ? AnyShapeStyle(tokens.accentGradient)
                                : AnyShapeStyle(.ultraThinMaterial),
                                in: RoundedRectangle(cornerRadius: 16, style: .continuous)
                            )
                            if !msg.isUser { Spacer() }
                        }
                    }
                }
                .padding(.horizontal, 16)
                .padding(.top, 12)
            }

            HStack(spacing: 8) {
                Button {
                    HapticEngine.shared.play(.medium)
                    voiceMgr.startListening { spoken in
                        store.sendAssistantMessage(spoken)
                    } onError: { err in
                        store.showToast(err)
                    }
                } label: {
                    Image(systemName: voiceMgr.isListening ? "mic.fill" : "mic")
                        .font(.title3)
                        .foregroundStyle(voiceMgr.isListening ? .white : tokens.accent)
                        .frame(width: 44, height: 44)
                        .background(voiceMgr.isListening ? Color.red : Color.primary.opacity(0.08), in: Circle())
                }
                .buttonStyle(LiquidPressStyle())

                TextField("Ask Buraq or type command...", text: $input)
                    .textFieldStyle(.roundedBorder)
                    .onSubmit { send() }

                Button {
                    send()
                } label: {
                    Image(systemName: "arrow.up.circle.fill")
                        .font(.title2)
                        .foregroundStyle(tokens.accent)
                }
            }
            .padding(.horizontal, 16)
            .padding(.bottom, 74)
        }
    }

    private func send() {
        let text = input
        input = ""
        store.sendAssistantMessage(text)
    }
}
