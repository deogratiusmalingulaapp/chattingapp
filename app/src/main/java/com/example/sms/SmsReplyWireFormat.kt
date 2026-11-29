package com.example.sms

/**
 * Encodes reply context as ordinary SMS text for phones without LoveChat.
 * LoveChat recognizes the prefix and displays the quote as a reply preview.
 */
object SmsReplyWireFormat {
    private const val HEADER = "↪ Replied to: "

    data class ParsedReply(val quotedText: String, val body: String)

    fun encode(body: String, quotedText: String?): String {
        val quote = quotedText
            ?.replace('\r', ' ')
            ?.replace('\n', ' ')
            ?.trim()
            ?.take(120)
            .orEmpty()
        if (quote.isBlank()) return body
        return "$HEADER$quote\n\n$body"
    }

    fun decode(wireText: String): ParsedReply? {
        if (!wireText.startsWith(HEADER)) return null
        val separator = wireText.indexOf("\n\n")
        if (separator < 0) return null
        val lineEnd = wireText.indexOf('\n')
        if (lineEnd < 0 || lineEnd > separator) return null
        val quote = wireText.substring(HEADER.length, lineEnd).trim().take(120)
        val body = wireText.substring(separator + 2)
        if (quote.isBlank() || body.isBlank()) return null
        return ParsedReply(quotedText = quote, body = body)
    }
}
