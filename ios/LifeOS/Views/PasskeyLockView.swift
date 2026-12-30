import SwiftUI
import LocalAuthentication

struct PasskeyLockView: View {
    @ObservedObject var store: LifeOsStore
    let tokens: LifeOsPaletteTokens

    @State private var pin: String = ""
    @State private var errorMsg: String? = nil
    @State private var shakeOffset: CGFloat = 0

    private var hasPin: Bool { !store.state.profile.passkeyPinHash.isEmpty }
    private var bioEnabled: Bool { store.state.profile.biometricEnabled }

    var body: some View {
        LiquidGlassBackground(tokens: tokens) {
            VStack(spacing: 24) {
                Spacer()

                VStack(spacing: 12) {
                    Circle()
                        .fill(tokens.accentGradient)
                        .frame(width: 66, height: 66)
                        .overlay(
                            Image(systemName: "lock.fill")
                                .font(.title2)
                                .foregroundStyle(.white)
                        )

                    Text("Welcome back, \(store.state.profile.name)")
                        .font(.system(size: 22, weight: .semibold, design: .serif))
                        .multilineTextAlignment(.center)

                    Text(hasPin ? "Enter your 6-digit PIN or use Face ID / Touch ID" : "Unlock with Face ID or Touch ID")
                        .font(.caption)
                        .foregroundStyle(.secondary)

                    if hasPin {
                        HStack(spacing: 14) {
                            ForEach(0..<6, id: \.self) { idx in
                                Circle()
                                    .fill(idx < pin.count ? tokens.accent : Color.primary.opacity(0.18))
                                    .frame(width: 15, height: 15)
                                    .scaleEffect(idx < pin.count ? 1.2 : 1.0)
                                    .animation(.spring(response: 0.22, dampingFraction: 0.6), value: pin.count)
                            }
                        }
                        .offset(x: shakeOffset)
                        .padding(.top, 12)
                    }

                    if let errorMsg {
                        Text(errorMsg)
                            .font(.caption.weight(.medium))
                            .foregroundStyle(.red)
                    }
                }

                Spacer()

                if hasPin {
                    LiquidGlassCard(cornerRadius: 28, tokens: tokens) {
                        VStack(spacing: 14) {
                            ForEach([[1, 2, 3], [4, 5, 6], [7, 8, 9]], id: \.self) { row in
                                HStack(spacing: 22) {
                                    ForEach(row, id: \.self) { digit in
                                        pinButton("\(digit)") { appendDigit("\(digit)") }
                                    }
                                }
                            }
                            HStack(spacing: 22) {
                                if bioEnabled {
                                    Button {
                                        HapticEngine.shared.play(.medium)
                                        authenticateBiometrics()
                                    } label: {
                                        Image(systemName: "faceid")
                                            .font(.title2)
                                            .foregroundStyle(tokens.accent)
                                            .frame(width: 68, height: 68)
                                            .background(.thinMaterial, in: Circle())
                                    }
                                    .buttonStyle(LiquidPressStyle())
                                } else {
                                    Color.clear.frame(width: 68, height: 68)
                                }

                                pinButton("0") { appendDigit("0") }

                                Button {
                                    HapticEngine.shared.play(.light)
                                    if !pin.isEmpty { pin.removeLast() }
                                } label: {
                                    Image(systemName: "delete.left.fill")
                                        .font(.title3)
                                        .foregroundStyle(.secondary)
                                        .frame(width: 68, height: 68)
                                        .background(.thinMaterial, in: Circle())
                                }
                                .buttonStyle(LiquidPressStyle())
                            }
                        }
                    }
                } else {
                    LiquidGradientButton(title: "Unlock with Face ID / Touch ID", systemImage: "faceid", tokens: tokens) {
                        authenticateBiometrics()
                    }
                }

                Spacer().frame(height: 8)
            }
            .padding(24)
            .onAppear {
                if bioEnabled {
                    authenticateBiometrics()
                }
            }
        }
    }

    private func pinButton(_ label: String, action: @escaping () -> Void) -> some View {
        Button {
            HapticEngine.shared.play(.selection)
            action()
        } label: {
            Text(label)
                .font(.system(size: 24, weight: .semibold, design: .rounded))
                .frame(width: 68, height: 68)
                .background(.thinMaterial, in: Circle())
        }
        .buttonStyle(LiquidPressStyle())
    }

    private func appendDigit(_ d: String) {
        errorMsg = nil
        guard pin.count < 6 else { return }
        pin.append(d)
        if pin.count == 6 {
            if store.verifyPasskeyPin(pin) {
                HapticEngine.shared.play(.success)
                store.isAppLocked = false
            } else {
                HapticEngine.shared.play(.error)
                errorMsg = "Incorrect 6-digit PIN"
                pin = ""
                withAnimation(.default) { shakeOffset = -16 }
                DispatchQueue.main.asyncAfter(deadline: .now() + 0.08) {
                    withAnimation(.spring(response: 0.2, dampingFraction: 0.35)) { shakeOffset = 0 }
                }
            }
        }
    }

    private func authenticateBiometrics() {
        let context = LAContext()
        var err: NSError?
        if context.canEvaluatePolicy(.deviceOwnerAuthenticationWithBiometrics, error: &err) {
            context.evaluatePolicy(.deviceOwnerAuthenticationWithBiometrics, localizedReason: "Unlock Life OS") { success, _ in
                Task { @MainActor in
                    if success {
                        HapticEngine.shared.play(.success)
                        store.isAppLocked = false
                    }
                }
            }
        } else if context.canEvaluatePolicy(.deviceOwnerAuthentication, error: &err) {
            context.evaluatePolicy(.deviceOwnerAuthentication, localizedReason: "Unlock Life OS") { success, _ in
                Task { @MainActor in
                    if success {
                        HapticEngine.shared.play(.success)
                        store.isAppLocked = false
                    }
                }
            }
        }
    }
}
