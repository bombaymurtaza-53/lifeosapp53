import SwiftUI
import AuthenticationServices

struct SplashView: View {
    let tokens: LifeOsPaletteTokens
    @State private var progress: Double = 0.1

    var body: some View {
        LiquidGlassBackground(tokens: tokens) {
            VStack(spacing: 14) {
                LifeOsBrandLogoView(iconSize: 132, showWordmark: false, tokens: tokens)
                    .shadow(color: .black.opacity(0.14), radius: 18, y: 8)
                Text("Built to Keep You Ahead.")
                    .font(.subheadline.weight(.medium))
                    .foregroundStyle(.secondary)
                GradientProgressBar(progress: progress, tokens: tokens, height: 5)
                    .frame(width: 210)
                    .padding(.top, 8)
                Text("A little clarity. A fresh start.")
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
            .padding(32)
            .onAppear {
                withAnimation(.easeInOut(duration: 1.15)) {
                    progress = 1.0
                }
            }
        }
    }
}

private enum AuthMode {
    case login, signup, forgot
}

struct AuthView: View {
    @ObservedObject var store: LifeOsStore
    let tokens: LifeOsPaletteTokens

    @State private var mode: AuthMode = .login
    @State private var name = ""
    @State private var email = ""
    @State private var password = ""
    @State private var otp = ""
    @State private var newPassword = ""
    @State private var otpSent = false
    @State private var errorMsg: String? = nil
    @State private var infoMsg: String? = nil
    @State private var showGoogleSheet = false
    @State private var googleEmail = ""
    @State private var googleName = ""

    var body: some View {
        LiquidGlassBackground(tokens: tokens) {
            ScrollView {
                VStack(spacing: 20) {
                    HStack {
                        LifeOsBrandLogoView(iconSize: 34, showWordmark: true, tokens: tokens)
                        Spacer()
                        HStack(spacing: 8) {
                            ForEach(AppPalette.allCases) { pal in
                                Circle()
                                    .fill(swatchColor(pal))
                                    .frame(width: store.state.profile.palette == pal ? 20 : 15, height: store.state.profile.palette == pal ? 20 : 15)
                                    .overlay(
                                        Circle().stroke(.white, lineWidth: store.state.profile.palette == pal ? 2 : 0)
                                    )
                                    .onTapGesture { store.setPalette(pal) }
                            }
                        }
                        .padding(.horizontal, 10)
                        .padding(.vertical, 6)
                        .background(.ultraThinMaterial, in: Capsule())
                    }

                    VStack(spacing: 6) {
                        Text("YOUR LIFE. A LITTLE LIGHTER.")
                            .font(.caption2.bold())
                            .tracking(1.4)
                            .foregroundStyle(tokens.accent)
                        HStack(spacing: 4) {
                            Text("Space to")
                                .font(.system(size: 30, weight: .bold, design: .serif))
                            Text("be you.")
                                .font(.system(size: 30, weight: .bold, design: .serif))
                                .italic()
                        }
                    }
                    .padding(.top, 12)

                    LiquidGlassCard(cornerRadius: 26, tokens: tokens) {
                        VStack(spacing: 14) {
                            Circle()
                                .fill(tokens.accentGradient)
                                .frame(width: 54, height: 54)
                                .overlay(
                                    Image(systemName: mode == .login ? "person.fill" : (mode == .signup ? "person.badge.plus.fill" : "lock.rotation"))
                                        .font(.title2)
                                        .foregroundStyle(.white)
                                )

                            Text(mode == .login ? "Welcome back." : (mode == .signup ? "Create fresh workspace." : "Reset via 6-Digit OTP"))
                                .font(.system(size: 22, weight: .semibold, design: .serif))
                                .multilineTextAlignment(.center)

                            Text(mode == .login ? "Sign in to your private Life OS database." : (mode == .signup ? "Every new account starts with a fresh database." : "We'll send a 6-digit verification OTP notification."))
                                .font(.caption)
                                .foregroundStyle(.secondary)
                                .multilineTextAlignment(.center)

                            if mode == .signup {
                                TextField("Full Name", text: $name)
                                    .textFieldStyle(.roundedBorder)
                                    .textContentType(.name)
                            }

                            TextField("Email", text: $email)
                                .textFieldStyle(.roundedBorder)
                                .keyboardType(.emailAddress)
                                .textInputAutocapitalization(.never)
                                .autocorrectionDisabled()
                                .textContentType(.emailAddress)

                            if mode != .forgot {
                                SecureField("Password (min 6 chars)", text: $password)
                                    .textFieldStyle(.roundedBorder)
                                    .textContentType(.password)
                            } else if otpSent {
                                TextField("6-Digit OTP", text: $otp)
                                    .textFieldStyle(.roundedBorder)
                                    .keyboardType(.numberPad)
                                    .onChange(of: otp) { _, val in
                                        let digits = String(val.filter(\.isNumber).prefix(6))
                                        if digits != val { otp = digits }
                                    }
                                SecureField("New Password", text: $newPassword)
                                    .textFieldStyle(.roundedBorder)
                            }

                            if let infoMsg {
                                Text(infoMsg)
                                    .font(.caption.weight(.medium))
                                    .foregroundStyle(.green)
                                    .frame(maxWidth: .infinity, alignment: .leading)
                            }
                            if let errorMsg {
                                Text(errorMsg)
                                    .font(.caption.weight(.medium))
                                    .foregroundStyle(.red)
                                    .frame(maxWidth: .infinity, alignment: .leading)
                            }

                            LiquidGradientButton(
                                title: mode == .login ? "Log in" : (mode == .signup ? "Create fresh account" : (otpSent ? "Verify OTP & Reset" : "Send 6-Digit OTP")),
                                systemImage: mode == .login ? "arrow.right.circle.fill" : (mode == .signup ? "person.badge.plus" : "checkmark.shield.fill"),
                                tokens: tokens
                            ) {
                                errorMsg = nil
                                infoMsg = nil
                                switch mode {
                                case .login:
                                    errorMsg = store.loginWithEmail(email: email, password: password)
                                case .signup:
                                    errorMsg = store.createAccount(name: name, email: email, password: password)
                                case .forgot:
                                    if !otpSent {
                                        let res = store.requestResetOtp(email: email)
                                        if let err = res.error {
                                            errorMsg = err
                                        } else {
                                            otpSent = true
                                            infoMsg = "6-digit OTP sent via notification!"
                                        }
                                    } else {
                                        errorMsg = store.verifyOtpAndReset(email: email, otp: otp, newPassword: newPassword)
                                    }
                                }
                            }

                            if mode != .forgot {
                                Button {
                                    HapticEngine.shared.play(.medium)
                                    googleEmail = email
                                    showGoogleSheet = true
                                } label: {
                                    HStack(spacing: 8) {
                                        Image(systemName: "g.circle.fill")
                                            .font(.title3)
                                            .foregroundStyle(tokens.accent)
                                        Text("Continue with Google")
                                            .font(.subheadline.weight(.semibold))
                                    }
                                    .frame(maxWidth: .infinity)
                                    .frame(height: 46)
                                    .background(.thinMaterial, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                                }
                                .buttonStyle(LiquidPressStyle())

                                SignInWithAppleButton(.continue) { request in
                                    request.requestedScopes = [.fullName, .email]
                                } onCompletion: { result in
                                    switch result {
                                    case .success(let auth):
                                        if let cred = auth.credential as? ASAuthorizationAppleIDCredential {
                                            let full = [cred.fullName?.givenName, cred.fullName?.familyName].compactMap { $0 }.joined(separator: " ")
                                            let appleEmail = cred.email ?? "\(cred.user.prefix(10))@privaterelay.appleid.com"
                                            errorMsg = store.loginWithOAuth(provider: "apple", email: appleEmail, name: full.isEmpty ? "Apple User" : full, subjectId: cred.user)
                                        }
                                    case .failure:
                                        HapticEngine.shared.play(.error)
                                    }
                                }
                                .signInWithAppleButtonStyle(tokens.isDark ? .white : .black)
                                .frame(height: 46)
                                .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                            }

                            HStack {
                                Button(mode == .signup ? "Have an account? Log in" : "Create an account") {
                                    HapticEngine.shared.play(.light)
                                    errorMsg = nil; infoMsg = nil; otpSent = false
                                    withAnimation(.spring()) {
                                        mode = mode == .signup ? .login : .signup
                                    }
                                }
                                .font(.caption.weight(.semibold))
                                .foregroundStyle(tokens.accent)

                                Spacer()

                                Button(mode == .forgot ? "Back to login" : "Forgot password?") {
                                    HapticEngine.shared.play(.light)
                                    errorMsg = nil; infoMsg = nil; otpSent = false; otp = ""; newPassword = ""
                                    withAnimation(.spring()) {
                                        mode = mode == .forgot ? .login : .forgot
                                    }
                                }
                                .font(.caption)
                                .foregroundStyle(.secondary)
                            }
                            .padding(.top, 4)

                            Text("Designed by Buraq Studios · All rights reserved")
                                .font(.caption2)
                                .foregroundStyle(.secondary)
                        }
                    }
                }
                .padding(.horizontal, 20)
                .padding(.vertical, 16)
            }
        }
        .sheet(isPresented: $showGoogleSheet) {
            NavigationStack {
                Form {
                    Section("Google Account") {
                        TextField("Full Name", text: $googleName)
                        TextField("Google Email (@gmail.com)", text: $googleEmail)
                            .keyboardType(.emailAddress)
                            .textInputAutocapitalization(.never)
                    }
                    Section {
                        Button("Sign In with Google") {
                            errorMsg = store.loginWithOAuth(provider: "google", email: googleEmail, name: googleName.isEmpty ? nil : googleName, subjectId: nil)
                            showGoogleSheet = false
                        }
                    }
                }
                .navigationTitle("Continue with Google")
                .toolbar {
                    ToolbarItem(placement: .cancellationAction) {
                        Button("Cancel") { showGoogleSheet = false }
                    }
                }
            }
            .presentationDetents([.medium])
        }
    }

    private func swatchColor(_ pal: AppPalette) -> Color {
        switch pal {
        case .blue: return .blue
        case .brown: return .brown
        case .peach: return .orange
        }
    }
}
