import Foundation

enum ParsedVoiceAction {
    case addTransaction(amount: Double, type: TransactionType, category: String, description: String, splitCount: Int?)
    case addTimedTask(title: String, category: String, priority: TaskPriority, date: Date, timeString: String)
    case query(String)
}

enum VoiceCommandParser {
    static func parse(_ input: String) -> ParsedVoiceAction {
        let trimmed = input.trimmingCharacters(in: .whitespacesAndNewlines)
        let lower = trimmed.lowercased()

        // 1. Money transaction parsing
        let expenseTriggers = ["spent", "paid", "expense", "bought", "add ", "log "]
        let incomeTriggers = ["received", "earned", "income", "salary", "credited"]
        if let amount = extractNumber(from: lower),
           (expenseTriggers.contains { lower.contains($0) } || incomeTriggers.contains { lower.contains($0) } || lower.contains("₹") || lower.contains("rs")) {
            let isIncome = incomeTriggers.contains { lower.contains($0) }
            let type: TransactionType = isIncome ? .income : .expense
            let category = detectCategory(lower)
            let splitCount = extractSplitCount(lower)
            let desc = trimmed.isEmpty ? category : trimmed
            return .addTransaction(amount: amount, type: type, category: category, description: desc, splitCount: splitCount)
        }

        // 2. Task with time parsing
        if lower.contains("remind") || lower.contains("task") || lower.contains("schedule") {
            if let (hour, minute) = extractTime(lower) {
                var comps = Calendar.current.dateComponents([.year, .month, .day], from: Date())
                if lower.contains("tomorrow") {
                    let tmrw = Calendar.current.date(byAdding: .day, value: 1, to: Date()) ?? Date()
                    comps = Calendar.current.dateComponents([.year, .month, .day], from: tmrw)
                }
                comps.hour = hour
                comps.minute = minute
                let targetDate = Calendar.current.date(from: comps) ?? Date()
                let timeStr = String(format: "%02d:%02d", hour, minute)
                let cleanTitle = trimmed
                    .replacingOccurrences(of: "add a task for", with: "", options: .caseInsensitive)
                    .replacingOccurrences(of: "remind me to", with: "", options: .caseInsensitive)
                    .trimmingCharacters(in: .whitespacesAndNewlines)
                return .addTimedTask(
                    title: cleanTitle.isEmpty ? "Scheduled Reminder" : cleanTitle,
                    category: "Personal",
                    priority: lower.contains("urgent") || lower.contains("high") ? .high : .medium,
                    date: targetDate,
                    timeString: timeStr
                )
            }
        }

        return .query(trimmed)
    }

    private static func extractNumber(from text: String) -> Double? {
        let pattern = #"([0-9]+(?:\.[0-9]{1,2})?)"#
        guard let regex = try? NSRegularExpression(pattern: pattern),
              let match = regex.firstMatch(in: text, range: NSRange(text.startIndex..., in: text)),
              let range = Range(match.range(at: 1), in: text) else {
            return nil
        }
        return Double(text[range])
    }

    private static func extractSplitCount(from text: String) -> Int? {
        let pattern = #"(?:to|among|split)\s+([0-9]+)\s*(?:people|friends|persons)"#
        guard let regex = try? NSRegularExpression(pattern: pattern),
              let match = regex.firstMatch(in: text, range: NSRange(text.startIndex..., in: text)),
              let range = Range(match.range(at: 1), in: text) else {
            return nil
        }
        return Int(text[range])
    }

    private static func extractTime(_ text: String) -> (Int, Int)? {
        let pattern = #"(\d{1,2})(?::(\d{2}))?\s*(am|pm)?"#
        guard let regex = try? NSRegularExpression(pattern: pattern),
              let match = regex.firstMatch(in: text, range: NSRange(text.startIndex..., in: text)),
              let hRange = Range(match.range(at: 1), in: text),
              var hour = Int(text[hRange]) else {
            return nil
        }
        var min = 0
        if let mRange = Range(match.range(at: 2), in: text) {
            min = Int(text[mRange]) ?? 0
        }
        if let ampmRange = Range(match.range(at: 3), in: text) {
            let ap = String(text[ampmRange]).lowercased()
            if ap == "pm" && hour < 12 { hour += 12 }
            if ap == "am" && hour == 12 { hour = 0 }
        }
        guard (0...23).contains(hour), (0...59).contains(min) else { return nil }
        return (hour, min)
    }

    private static func detectCategory(_ lower: String) -> String {
        if ["food", "coffee", "tea", "dinner", "lunch", "pizza", "swiggy", "zomato", "paav"].contains(where: { lower.contains($0) }) {
            return "Food"
        }
        if ["uber", "ola", "cab", "metro", "petrol", "fuel", "bus"].contains(where: { lower.contains($0) }) {
            return "Transport"
        }
        if ["amazon", "flipkart", "shop", "clothes", "mall"].contains(where: { lower.contains($0) }) {
            return "Shopping"
        }
        if ["bill", "electricity", "wifi", "recharge", "rent"].contains(where: { lower.contains($0) }) {
            return "Bills"
        }
        return "Other"
    }
}
