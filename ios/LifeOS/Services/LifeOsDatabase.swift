import Foundation
import SQLite3
import CryptoKit

private let SQLITE_TRANSIENT = unsafeBitCast(-1, to: sqlite3_destructor_type.self)

struct DbUserRecord {
    let userId: String
    let email: String
    let name: String
    let authProvider: String
    let googleSub: String?
}

enum AuthOpResult {
    case success(user: DbUserRecord, isNewUser: Bool)
    case error(String)
}

enum OtpOpResult {
    case sent(otp: String, email: String, userName: String)
    case error(String)
}

final class LifeOsDatabase {
    static let shared = LifeOsDatabase()

    private var db: OpaquePointer?
    private let encoder = JSONEncoder()
    private let decoder = JSONDecoder()

    private init() {
        openDatabase()
        createTables()
    }

    deinit {
        if let db { sqlite3_close(db) }
    }

    private func openDatabase() {
        let docs = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask).first!
        try? FileManager.default.createDirectory(at: docs, withIntermediateDirectories: true)
        let dbURL = docs.appendingPathComponent("lifeos_multiuser.sqlite")
        if sqlite3_open(dbURL.path, &db) != SQLITE_OK {
            db = nil
        }
    }

    private func exec(_ sql: String) {
        guard let db else { return }
        sqlite3_exec(db, sql, nil, nil, nil)
    }

    private func createTables() {
        exec("""
        CREATE TABLE IF NOT EXISTS users (
            user_id TEXT PRIMARY KEY,
            email TEXT UNIQUE NOT NULL,
            name TEXT NOT NULL,
            password_hash TEXT,
            password_salt TEXT,
            auth_provider TEXT NOT NULL,
            google_sub TEXT,
            created_at REAL NOT NULL,
            last_login_at REAL NOT NULL
        );
        """)
        exec("""
        CREATE TABLE IF NOT EXISTS otp_codes (
            email TEXT PRIMARY KEY,
            code_hash TEXT NOT NULL,
            expires_at REAL NOT NULL,
            attempts INTEGER NOT NULL DEFAULT 0
        );
        """)
        exec("""
        CREATE TABLE IF NOT EXISTS user_states (
            user_id TEXT PRIMARY KEY,
            state_json TEXT NOT NULL,
            updated_at REAL NOT NULL
        );
        """)
        exec("""
        CREATE TABLE IF NOT EXISTS active_session (
            id INTEGER PRIMARY KEY CHECK (id = 1),
            active_user_id TEXT
        );
        """)
    }

    static func isValidEmail(_ email: String) -> Bool {
        email.contains("@") && email.contains(".") && email.count >= 5
    }

    static func generateSalt() -> String {
        var bytes = [UInt8](repeating: 0, count: 16)
        _ = SecRandomCopyBytes(kSecRandomDefault, bytes.count, &bytes)
        return Data(bytes).base64EncodedString()
    }

    static func hashWithSalt(_ value: String, salt: String) -> String {
        let data = Data("\(salt):\(value)".utf8)
        let digest = SHA256.hash(data: data)
        return digest.map { String(format: "%02x", $0) }.joined()
    }

    func getActiveUserId() -> String? {
        guard let db else { return nil }
        var stmt: OpaquePointer?
        defer { sqlite3_finalize(stmt) }
        guard sqlite3_prepare_v2(db, "SELECT active_user_id FROM active_session WHERE id = 1", -1, &stmt, nil) == SQLITE_OK else {
            return nil
        }
        if sqlite3_step(stmt) == SQLITE_ROW, let cStr = sqlite3_column_text(stmt, 0) {
            return String(cString: cStr)
        }
        return nil
    }

    func setActiveUserId(_ userId: String?) {
        guard let db else { return }
        var stmt: OpaquePointer?
        defer { sqlite3_finalize(stmt) }
        guard sqlite3_prepare_v2(db, "INSERT OR REPLACE INTO active_session (id, active_user_id) VALUES (1, ?)", -1, &stmt, nil) == SQLITE_OK else {
            return
        }
        if let userId {
            sqlite3_bind_text(stmt, 1, (userId as NSString).utf8String, -1, SQLITE_TRANSIENT)
        } else {
            sqlite3_bind_null(stmt, 1)
        }
        sqlite3_step(stmt)
    }

    func getUserById(_ userId: String) -> DbUserRecord? {
        guard let db else { return nil }
        var stmt: OpaquePointer?
        defer { sqlite3_finalize(stmt) }
        guard sqlite3_prepare_v2(db, "SELECT user_id, email, name, auth_provider, google_sub FROM users WHERE user_id = ?", -1, &stmt, nil) == SQLITE_OK else {
            return nil
        }
        sqlite3_bind_text(stmt, 1, (userId as NSString).utf8String, -1, SQLITE_TRANSIENT)
        guard sqlite3_step(stmt) == SQLITE_ROW else { return nil }
        return DbUserRecord(
            userId: String(cString: sqlite3_column_text(stmt, 0)),
            email: String(cString: sqlite3_column_text(stmt, 1)),
            name: String(cString: sqlite3_column_text(stmt, 2)),
            authProvider: String(cString: sqlite3_column_text(stmt, 3)),
            googleSub: sqlite3_column_text(stmt, 4).map { String(cString: $0) }
        )
    }

    func registerUser(name: String, email: String, password: String) -> AuthOpResult {
        let cleanEmail = email.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        let cleanName = name.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !cleanName.isEmpty else { return .error("Please enter your full name.") }
        guard Self.isValidEmail(cleanEmail) else { return .error("Please enter a valid email address.") }
        guard password.count >= 6 else { return .error("Password must be at least 6 characters.") }
        guard let db else { return .error("Database unavailable.") }

        var checkStmt: OpaquePointer?
        if sqlite3_prepare_v2(db, "SELECT user_id FROM users WHERE email = ?", -1, &checkStmt, nil) == SQLITE_OK {
            sqlite3_bind_text(checkStmt, 1, (cleanEmail as NSString).utf8String, -1, SQLITE_TRANSIENT)
            if sqlite3_step(checkStmt) == SQLITE_ROW {
                sqlite3_finalize(checkStmt)
                return .error("An account with this email already exists. Please log in.")
            }
        }
        sqlite3_finalize(checkStmt)

        let userId = UUID().uuidString
        let salt = Self.generateSalt()
        let hash = Self.hashWithSalt(password, salt: salt)
        let now = Date().timeIntervalSince1970

        var stmt: OpaquePointer?
        defer { sqlite3_finalize(stmt) }
        let sql = "INSERT INTO users (user_id, email, name, password_hash, password_salt, auth_provider, google_sub, created_at, last_login_at) VALUES (?, ?, ?, ?, ?, 'email', NULL, ?, ?)"
        guard sqlite3_prepare_v2(db, sql, -1, &stmt, nil) == SQLITE_OK else {
            return .error("Could not create account.")
        }
        sqlite3_bind_text(stmt, 1, (userId as NSString).utf8String, -1, SQLITE_TRANSIENT)
        sqlite3_bind_text(stmt, 2, (cleanEmail as NSString).utf8String, -1, SQLITE_TRANSIENT)
        sqlite3_bind_text(stmt, 3, (cleanName as NSString).utf8String, -1, SQLITE_TRANSIENT)
        sqlite3_bind_text(stmt, 4, (hash as NSString).utf8String, -1, SQLITE_TRANSIENT)
        sqlite3_bind_text(stmt, 5, (salt as NSString).utf8String, -1, SQLITE_TRANSIENT)
        sqlite3_bind_double(stmt, 6, now)
        sqlite3_bind_double(stmt, 7, now)
        guard sqlite3_step(stmt) == SQLITE_DONE else {
            return .error("Failed to save user.")
        }

        setActiveUserId(userId)
        return .success(user: DbUserRecord(userId: userId, email: cleanEmail, name: cleanName, authProvider: "email", googleSub: nil), isNewUser: true)
    }

    func loginWithEmail(email: String, password: String) -> AuthOpResult {
        let cleanEmail = email.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        guard Self.isValidEmail(cleanEmail) else { return .error("Please enter a valid email address.") }
        guard !password.isEmpty else { return .error("Please enter your password.") }
        guard let db else { return .error("Database unavailable.") }

        var stmt: OpaquePointer?
        defer { sqlite3_finalize(stmt) }
        let sql = "SELECT user_id, email, name, password_hash, password_salt, auth_provider, google_sub FROM users WHERE email = ?"
        guard sqlite3_prepare_v2(db, sql, -1, &stmt, nil) == SQLITE_OK else { return .error("Query failed.") }
        sqlite3_bind_text(stmt, 1, (cleanEmail as NSString).utf8String, -1, SQLITE_TRANSIENT)
        guard sqlite3_step(stmt) == SQLITE_ROW else {
            return .error("No account found for \(cleanEmail). Create a fresh account first.")
        }

        let userId = String(cString: sqlite3_column_text(stmt, 0))
        let storedHash = sqlite3_column_text(stmt, 3).map { String(cString: $0) } ?? ""
        let storedSalt = sqlite3_column_text(stmt, 4).map { String(cString: $0) } ?? ""
        let provider = String(cString: sqlite3_column_text(stmt, 5))
        let sub = sqlite3_column_text(stmt, 6).map { String(cString: $0) }

        if storedHash.isEmpty || storedSalt.isEmpty {
            return .error("This account uses \(provider.capitalized) Sign-In. Tap Continue with Google/Apple or reset password via OTP.")
        }
        guard Self.hashWithSalt(password, salt: storedSalt) == storedHash else {
            return .error("Incorrect password. Try again or reset via 6-digit OTP.")
        }

        let name = String(cString: sqlite3_column_text(stmt, 2))
        let emailOut = String(cString: sqlite3_column_text(stmt, 1))
        setActiveUserId(userId)
        return .success(user: DbUserRecord(userId: userId, email: emailOut, name: name, authProvider: provider, googleSub: sub), isNewUser: false)
    }

    func loginWithOAuth(provider: String, email: String, name: String?, subjectId: String?) -> AuthOpResult {
        let cleanEmail = email.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        guard Self.isValidEmail(cleanEmail) else { return .error("Enter a valid email address.") }
        let derivedName = name?.trimmingCharacters(in: .whitespacesAndNewlines).nilIfEmpty
            ?? cleanEmail.components(separatedBy: "@").first?.capitalized
            ?? "Life OS User"
        guard let db else { return .error("Database unavailable.") }

        var checkStmt: OpaquePointer?
        if sqlite3_prepare_v2(db, "SELECT user_id, email, name, google_sub FROM users WHERE email = ?", -1, &checkStmt, nil) == SQLITE_OK {
            sqlite3_bind_text(checkStmt, 1, (cleanEmail as NSString).utf8String, -1, SQLITE_TRANSIENT)
            if sqlite3_step(checkStmt) == SQLITE_ROW {
                let uid = String(cString: sqlite3_column_text(checkStmt, 0))
                let em = String(cString: sqlite3_column_text(checkStmt, 1))
                let nm = String(cString: sqlite3_column_text(checkStmt, 2))
                sqlite3_finalize(checkStmt)
                setActiveUserId(uid)
                return .success(user: DbUserRecord(userId: uid, email: em, name: nm, authProvider: provider, googleSub: subjectId), isNewUser: false)
            }
        }
        sqlite3_finalize(checkStmt)

        let userId = UUID().uuidString
        let now = Date().timeIntervalSince1970
        var insStmt: OpaquePointer?
        defer { sqlite3_finalize(insStmt) }
        let sql = "INSERT INTO users (user_id, email, name, password_hash, password_salt, auth_provider, google_sub, created_at, last_login_at) VALUES (?, ?, ?, NULL, NULL, ?, ?, ?, ?)"
        guard sqlite3_prepare_v2(db, sql, -1, &insStmt, nil) == SQLITE_OK else { return .error("OAuth save failed.") }
        sqlite3_bind_text(insStmt, 1, (userId as NSString).utf8String, -1, SQLITE_TRANSIENT)
        sqlite3_bind_text(insStmt, 2, (cleanEmail as NSString).utf8String, -1, SQLITE_TRANSIENT)
        sqlite3_bind_text(insStmt, 3, (derivedName as NSString).utf8String, -1, SQLITE_TRANSIENT)
        sqlite3_bind_text(insStmt, 4, (provider as NSString).utf8String, -1, SQLITE_TRANSIENT)
        if let subjectId {
            sqlite3_bind_text(insStmt, 5, (subjectId as NSString).utf8String, -1, SQLITE_TRANSIENT)
        } else {
            sqlite3_bind_null(insStmt, 5)
        }
        sqlite3_bind_double(insStmt, 6, now)
        sqlite3_bind_double(insStmt, 7, now)
        guard sqlite3_step(insStmt) == SQLITE_DONE else { return .error("OAuth insert failed.") }

        setActiveUserId(userId)
        return .success(user: DbUserRecord(userId: userId, email: cleanEmail, name: derivedName, authProvider: provider, googleSub: subjectId), isNewUser: true)
    }

    func requestPasswordResetOtp(email: String) -> OtpOpResult {
        let cleanEmail = email.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        guard Self.isValidEmail(cleanEmail) else { return .error("Enter a valid email address.") }
        guard let db else { return .error("Database unavailable.") }

        var checkStmt: OpaquePointer?
        var userName = ""
        if sqlite3_prepare_v2(db, "SELECT name FROM users WHERE email = ?", -1, &checkStmt, nil) == SQLITE_OK {
            sqlite3_bind_text(checkStmt, 1, (cleanEmail as NSString).utf8String, -1, SQLITE_TRANSIENT)
            guard sqlite3_step(checkStmt) == SQLITE_ROW else {
                sqlite3_finalize(checkStmt)
                return .error("No account registered with \(cleanEmail).")
            }
            userName = String(cString: sqlite3_column_text(checkStmt, 0))
        }
        sqlite3_finalize(checkStmt)

        let otp = String(format: "%06d", Int.random(in: 100000...999999))
        let otpHash = Self.hashWithSalt(otp, salt: cleanEmail)
        let expiresAt = Date().timeIntervalSince1970 + 600

        var stmt: OpaquePointer?
        defer { sqlite3_finalize(stmt) }
        guard sqlite3_prepare_v2(db, "INSERT OR REPLACE INTO otp_codes (email, code_hash, expires_at, attempts) VALUES (?, ?, ?, 0)", -1, &stmt, nil) == SQLITE_OK else {
            return .error("Could not generate OTP.")
        }
        sqlite3_bind_text(stmt, 1, (cleanEmail as NSString).utf8String, -1, SQLITE_TRANSIENT)
        sqlite3_bind_text(stmt, 2, (otpHash as NSString).utf8String, -1, SQLITE_TRANSIENT)
        sqlite3_bind_double(stmt, 3, expiresAt)
        sqlite3_step(stmt)

        return .sent(otp: otp, email: cleanEmail, userName: userName)
    }

    func verifyOtpAndResetPassword(email: String, otp: String, newPassword: String) -> AuthOpResult {
        let cleanEmail = email.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        let cleanOtp = otp.trimmingCharacters(in: .whitespacesAndNewlines)
        guard cleanOtp.count == 6, cleanOtp.allSatisfy(\.isNumber) else {
            return .error("Enter the 6-digit OTP code.")
        }
        guard newPassword.count >= 6 else {
            return .error("New password must be at least 6 characters.")
        }
        guard let db else { return .error("Database unavailable.") }

        var stmt: OpaquePointer?
        if sqlite3_prepare_v2(db, "SELECT code_hash, expires_at, attempts FROM otp_codes WHERE email = ?", -1, &stmt, nil) == SQLITE_OK {
            sqlite3_bind_text(stmt, 1, (cleanEmail as NSString).utf8String, -1, SQLITE_TRANSIENT)
            guard sqlite3_step(stmt) == SQLITE_ROW else {
                sqlite3_finalize(stmt)
                return .error("No active OTP found. Request a new 6-digit code.")
            }
            let codeHash = String(cString: sqlite3_column_text(stmt, 0))
            let expiresAt = sqlite3_column_double(stmt, 1)
            let attempts = Int(sqlite3_column_int(stmt, 2))
            sqlite3_finalize(stmt)

            if Date().timeIntervalSince1970 > expiresAt {
                deleteOtp(email: cleanEmail)
                return .error("OTP expired. Request a new 6-digit code.")
            }
            if attempts >= 5 {
                deleteOtp(email: cleanEmail)
                return .error("Too many failed attempts. Request a new 6-digit code.")
            }
            if Self.hashWithSalt(cleanOtp, salt: cleanEmail) != codeHash {
                var up: OpaquePointer?
                if sqlite3_prepare_v2(db, "UPDATE otp_codes SET attempts = ? WHERE email = ?", -1, &up, nil) == SQLITE_OK {
                    sqlite3_bind_int(up, 1, Int32(attempts + 1))
                    sqlite3_bind_text(up, 2, (cleanEmail as NSString).utf8String, -1, SQLITE_TRANSIENT)
                    sqlite3_step(up)
                }
                sqlite3_finalize(up)
                return .error("Invalid 6-digit OTP (\(4 - attempts) attempts left).")
            }
        } else {
            sqlite3_finalize(stmt)
            return .error("OTP lookup failed.")
        }

        let salt = Self.generateSalt()
        let hash = Self.hashWithSalt(newPassword, salt: salt)
        var upUser: OpaquePointer?
        if sqlite3_prepare_v2(db, "UPDATE users SET password_hash = ?, password_salt = ?, last_login_at = ? WHERE email = ?", -1, &upUser, nil) == SQLITE_OK {
            sqlite3_bind_text(upUser, 1, (hash as NSString).utf8String, -1, SQLITE_TRANSIENT)
            sqlite3_bind_text(upUser, 2, (salt as NSString).utf8String, -1, SQLITE_TRANSIENT)
            sqlite3_bind_double(upUser, 3, Date().timeIntervalSince1970)
            sqlite3_bind_text(upUser, 4, (cleanEmail as NSString).utf8String, -1, SQLITE_TRANSIENT)
            sqlite3_step(upUser)
        }
        sqlite3_finalize(upUser)
        deleteOtp(email: cleanEmail)

        var fetch: OpaquePointer?
        defer { sqlite3_finalize(fetch) }
        if sqlite3_prepare_v2(db, "SELECT user_id, email, name, auth_provider, google_sub FROM users WHERE email = ?", -1, &fetch, nil) == SQLITE_OK {
            sqlite3_bind_text(fetch, 1, (cleanEmail as NSString).utf8String, -1, SQLITE_TRANSIENT)
            if sqlite3_step(fetch) == SQLITE_ROW {
                let uid = String(cString: sqlite3_column_text(fetch, 0))
                setActiveUserId(uid)
                return .success(
                    user: DbUserRecord(
                        userId: uid,
                        email: String(cString: sqlite3_column_text(fetch, 1)),
                        name: String(cString: sqlite3_column_text(fetch, 2)),
                        authProvider: String(cString: sqlite3_column_text(fetch, 3)),
                        googleSub: sqlite3_column_text(fetch, 4).map { String(cString: $0) }
                    ),
                    isNewUser: false
                )
            }
        }
        return .error("Account not found.")
    }

    private func deleteOtp(email: String) {
        guard let db else { return }
        var del: OpaquePointer?
        if sqlite3_prepare_v2(db, "DELETE FROM otp_codes WHERE email = ?", -1, &del, nil) == SQLITE_OK {
            sqlite3_bind_text(del, 1, (email as NSString).utf8String, -1, SQLITE_TRANSIENT)
            sqlite3_step(del)
        }
        sqlite3_finalize(del)
    }

    func loadOrCreateState(for user: DbUserRecord) -> LifeOsState {
        if let raw = loadStateJson(userId: user.userId),
           let data = raw.data(using: .utf8),
           var decoded = try? decoder.decode(LifeOsState.self, from: data) {
            decoded.isLoggedIn = true
            decoded.profile.userId = user.userId
            decoded.profile.email = user.email
            decoded.profile.authProvider = user.authProvider
            if decoded.profile.name.isEmpty { decoded.profile.name = user.name }
            return decoded
        }
        let fresh = LifeOsState(
            isLoggedIn: true,
            profile: UserProfile(
                userId: user.userId,
                authProvider: user.authProvider,
                name: user.name,
                email: user.email,
                payeeName: user.name,
                alwaysVoiceOutput: true,
                hapticsEnabled: true,
                xp: 0
            ),
            wallets: [
                WalletItem(name: "Main Wallet", walletType: "Cash & UPI", balance: 0.0)
            ],
            chatMessages: [
                ChatMessage(
                    isUser: false,
                    text: "Welcome to Life OS for iOS, \(user.name)! Your fresh workspace is ready. Ask me to add tasks, log expenses, set goals, or launch Life Wallet payments.",
                    timestamp: "Just now"
                )
            ]
        )
        saveState(fresh)
        return fresh
    }

    func loadActiveState() -> LifeOsState {
        guard let uid = getActiveUserId(), let user = getUserById(uid) else {
            setActiveUserId(nil)
            return LifeOsState(isLoggedIn: false)
        }
        return loadOrCreateState(for: user)
    }

    func saveState(_ state: LifeOsState) {
        let uid = state.profile.userId.nilIfEmpty ?? getActiveUserId() ?? ""
        guard !uid.isEmpty,
              let data = try? encoder.encode(state),
              let str = String(data: data, encoding: .utf8),
              let db else { return }

        var stmt: OpaquePointer?
        defer { sqlite3_finalize(stmt) }
        if sqlite3_prepare_v2(db, "INSERT OR REPLACE INTO user_states (user_id, state_json, updated_at) VALUES (?, ?, ?)", -1, &stmt, nil) == SQLITE_OK {
            sqlite3_bind_text(stmt, 1, (uid as NSString).utf8String, -1, SQLITE_TRANSIENT)
            sqlite3_bind_text(stmt, 2, (str as NSString).utf8String, -1, SQLITE_TRANSIENT)
            sqlite3_bind_double(stmt, 3, Date().timeIntervalSince1970)
            sqlite3_step(stmt)
        }
    }

    private func loadStateJson(userId: String) -> String? {
        guard let db else { return nil }
        var stmt: OpaquePointer?
        defer { sqlite3_finalize(stmt) }
        guard sqlite3_prepare_v2(db, "SELECT state_json FROM user_states WHERE user_id = ?", -1, &stmt, nil) == SQLITE_OK else {
            return nil
        }
        sqlite3_bind_text(stmt, 1, (userId as NSString).utf8String, -1, SQLITE_TRANSIENT)
        if sqlite3_step(stmt) == SQLITE_ROW, let cStr = sqlite3_column_text(stmt, 0) {
            return String(cString: cStr)
        }
        return nil
    }
}

private extension String {
    var nilIfEmpty: String? {
        isEmpty ? nil : self
    }
}
