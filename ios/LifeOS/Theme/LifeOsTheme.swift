import SwiftUI

struct LifeOsPaletteTokens {
    let accent: Color
    let accentLight: Color
    let bgTop: Color
    let bgBottom: Color
    let orbPrimary: Color
    let orbSecondary: Color
    let isDark: Bool
    let isBlackHat: Bool

    var accentGradient: LinearGradient {
        LinearGradient(colors: [accent, accentLight], startPoint: .topLeading, endPoint: .bottomTrailing)
    }
}

extension LifeOsPaletteTokens {
    static func resolve(palette: AppPalette, isDark: Bool, blackHat: Bool) -> LifeOsPaletteTokens {
        if blackHat {
            return LifeOsPaletteTokens(
                accent: Color(red: 0.96, green: 0.96, blue: 0.97),
                accentLight: Color(red: 0.65, green: 0.65, blue: 0.70),
                bgTop: Color(red: 0.03, green: 0.03, blue: 0.04),
                bgBottom: Color(red: 0.09, green: 0.09, blue: 0.11),
                orbPrimary: Color.white.opacity(0.12),
                orbSecondary: Color.gray.opacity(0.10),
                isDark: true,
                isBlackHat: true
            )
        }
        switch palette {
        case .blue:
            return isDark
                ? LifeOsPaletteTokens(
                    accent: Color(red: 0.18, green: 0.83, blue: 0.75),
                    accentLight: Color(red: 0.22, green: 0.74, blue: 0.97),
                    bgTop: Color(red: 0.04, green: 0.05, blue: 0.07),
                    bgBottom: Color(red: 0.07, green: 0.11, blue: 0.16),
                    orbPrimary: Color(red: 0.18, green: 0.83, blue: 0.75).opacity(0.22),
                    orbSecondary: Color(red: 0.22, green: 0.74, blue: 0.97).opacity(0.18),
                    isDark: true,
                    isBlackHat: false
                )
                : LifeOsPaletteTokens(
                    accent: Color(red: 0.05, green: 0.58, blue: 0.53),
                    accentLight: Color(red: 0.01, green: 0.52, blue: 0.78),
                    bgTop: Color(red: 0.96, green: 0.97, blue: 0.98),
                    bgBottom: Color(red: 0.89, green: 0.93, blue: 0.96),
                    orbPrimary: Color(red: 0.05, green: 0.58, blue: 0.53).opacity(0.16),
                    orbSecondary: Color(red: 0.22, green: 0.74, blue: 0.97).opacity(0.14),
                    isDark: false,
                    isBlackHat: false
                )
        case .brown:
            return isDark
                ? LifeOsPaletteTokens(
                    accent: Color(red: 0.88, green: 0.62, blue: 0.40),
                    accentLight: Color(red: 0.95, green: 0.78, blue: 0.62),
                    bgTop: Color(red: 0.07, green: 0.05, blue: 0.04),
                    bgBottom: Color(red: 0.12, green: 0.09, blue: 0.07),
                    orbPrimary: Color(red: 0.88, green: 0.62, blue: 0.40).opacity(0.20),
                    orbSecondary: Color(red: 0.78, green: 0.53, blue: 0.26).opacity(0.14),
                    isDark: true,
                    isBlackHat: false
                )
                : LifeOsPaletteTokens(
                    accent: Color(red: 0.61, green: 0.36, blue: 0.15),
                    accentLight: Color(red: 0.85, green: 0.54, blue: 0.31),
                    bgTop: Color(red: 0.97, green: 0.96, blue: 0.93),
                    bgBottom: Color(red: 0.92, green: 0.88, blue: 0.82),
                    orbPrimary: Color(red: 0.85, green: 0.54, blue: 0.31).opacity(0.16),
                    orbSecondary: Color(red: 0.61, green: 0.36, blue: 0.15).opacity(0.12),
                    isDark: false,
                    isBlackHat: false
                )
        case .peach:
            return isDark
                ? LifeOsPaletteTokens(
                    accent: Color(red: 0.96, green: 0.54, blue: 0.46),
                    accentLight: Color(red: 0.98, green: 0.70, blue: 0.65),
                    bgTop: Color(red: 0.08, green: 0.05, blue: 0.05),
                    bgBottom: Color(red: 0.14, green: 0.08, blue: 0.10),
                    orbPrimary: Color(red: 0.96, green: 0.54, blue: 0.46).opacity(0.20),
                    orbSecondary: Color(red: 0.98, green: 0.60, blue: 0.57).opacity(0.14),
                    isDark: true,
                    isBlackHat: false
                )
                : LifeOsPaletteTokens(
                    accent: Color(red: 0.83, green: 0.36, blue: 0.28),
                    accentLight: Color(red: 0.96, green: 0.54, blue: 0.46),
                    bgTop: Color(red: 0.98, green: 0.96, blue: 0.95),
                    bgBottom: Color(red: 0.95, green: 0.88, blue: 0.86),
                    orbPrimary: Color(red: 0.96, green: 0.54, blue: 0.46).opacity(0.18),
                    orbSecondary: Color(red: 0.98, green: 0.70, blue: 0.65).opacity(0.14),
                    isDark: false,
                    isBlackHat: false
                )
        }
    }
}

struct LiquidGlassBackground<Content: View>: View {
    let tokens: LifeOsPaletteTokens
    @ViewBuilder let content: () -> Content
    @State private var animateOrbs = false

    var body: some View {
        ZStack {
            LinearGradient(colors: [tokens.bgTop, tokens.bgBottom], startPoint: .top, endPoint: .bottom)
                .ignoresSafeArea()

            GeometryReader { geo in
                Circle()
                    .fill(RadialGradient(colors: [tokens.orbPrimary, .clear], center: .center, startRadius: 10, endRadius: geo.size.width * 0.55))
                    .frame(width: geo.size.width * 1.1, height: geo.size.width * 1.1)
                    .offset(
                        x: animateOrbs ? -geo.size.width * 0.25 : -geo.size.width * 0.35,
                        y: animateOrbs ? -geo.size.height * 0.08 : -geo.size.height * 0.16
                    )

                Circle()
                    .fill(RadialGradient(colors: [tokens.orbSecondary, .clear], center: .center, startRadius: 10, endRadius: geo.size.width * 0.6))
                    .frame(width: geo.size.width * 1.2, height: geo.size.width * 1.2)
                    .offset(
                        x: animateOrbs ? geo.size.width * 0.22 : geo.size.width * 0.34,
                        y: animateOrbs ? geo.size.height * 0.48 : geo.size.height * 0.58
                    )
            }
            .ignoresSafeArea()
            .onAppear {
                withAnimation(.easeInOut(duration: 8).repeatForever(autoreverses: true)) {
                    animateOrbs = true
                }
            }

            content()
        }
    }
}

struct LiquidGlassCard<Content: View>: View {
    var cornerRadius: CGFloat = 24
    var tokens: LifeOsPaletteTokens
    @ViewBuilder let content: () -> Content

    var body: some View {
        content()
            .padding(16)
            .background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: cornerRadius, style: .continuous))
            .overlay(
                RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                    .strokeBorder(
                        LinearGradient(
                            colors: [.white.opacity(tokens.isDark ? 0.28 : 0.78), tokens.accent.opacity(0.22), .white.opacity(0.1)],
                            startPoint: .topLeading,
                            endPoint: .bottomTrailing
                        ),
                        lineWidth: 1
                    )
            )
            .shadow(color: .black.opacity(tokens.isDark ? 0.28 : 0.07), radius: 14, x: 0, y: 6)
    }
}

struct LiquidGradientButton: View {
    let title: String
    var systemImage: String? = nil
    let tokens: LifeOsPaletteTokens
    var haptic: HapticStyle = .medium
    let action: () -> Void

    var body: some View {
        Button {
            HapticEngine.shared.play(haptic)
            action()
        } label: {
            HStack(spacing: 8) {
                if let systemImage {
                    Image(systemName: systemImage)
                        .font(.system(size: 15, weight: .semibold))
                }
                Text(title)
                    .font(.system(size: 15, weight: .semibold, design: .rounded))
            }
            .foregroundStyle(tokens.isBlackHat ? .black : .white)
            .frame(maxWidth: .infinity)
            .frame(height: 48)
            .background(tokens.accentGradient, in: RoundedRectangle(cornerRadius: 15, style: .continuous))
            .shadow(color: tokens.accent.opacity(0.28), radius: 10, x: 0, y: 4)
        }
        .buttonStyle(LiquidPressStyle())
    }
}

struct LiquidPressStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .scaleEffect(configuration.isPressed ? 0.965 : 1.0)
            .animation(.spring(response: 0.24, dampingFraction: 0.65), value: configuration.isPressed)
    }
}

struct GradientProgressBar: View {
    let progress: Double
    let tokens: LifeOsPaletteTokens
    var height: CGFloat = 7
    var isDanger: Bool = false

    var body: some View {
        GeometryReader { geo in
            ZStack(alignment: .leading) {
                Capsule()
                    .fill(Color.primary.opacity(0.09))
                Capsule()
                    .fill(
                        isDanger
                        ? LinearGradient(colors: [.red, .orange], startPoint: .leading, endPoint: .trailing)
                        : tokens.accentGradient
                    )
                    .frame(width: max(0, min(1, progress)) * geo.size.width)
                    .animation(.spring(response: 0.45, dampingFraction: 0.8), value: progress)
            }
        }
        .frame(height: height)
    }
}

struct EditorialStatRing: View {
    let progress: Double
    let centerText: String
    let tokens: LifeOsPaletteTokens
    var size: CGFloat = 54

    var body: some View {
        ZStack {
            Circle()
                .stroke(Color.primary.opacity(0.1), lineWidth: 5)
            Circle()
                .trim(from: 0, to: max(0, min(1, progress)))
                .stroke(tokens.accentGradient, style: StrokeStyle(lineWidth: 5, lineCap: .round))
                .rotationEffect(.degrees(-90))
                .animation(.easeOut(duration: 0.6), value: progress)
            Text(centerText)
                .font(.system(size: 12, weight: .bold, design: .rounded))
                .monospacedDigit()
        }
        .frame(width: size, height: size)
    }
}

struct LifeOsBrandLogoView: View {
    var iconSize: CGFloat = 34
    var showWordmark: Bool = true
    var tokens: LifeOsPaletteTokens

    var body: some View {
        HStack(spacing: 8) {
            Image("BrandLogo")
                .resizable()
                .scaledToFit()
                .frame(width: iconSize, height: iconSize)
                .clipShape(RoundedRectangle(cornerRadius: iconSize * 0.22, style: .continuous))
            if showWordmark {
                HStack(spacing: 0) {
                    Text("Life")
                        .font(.system(size: iconSize * 0.56, weight: .bold, design: .rounded))
                    Text("OS")
                        .font(.system(size: iconSize * 0.56, weight: .bold, design: .rounded))
                        .foregroundStyle(tokens.accent)
                }
            }
        }
    }
}
