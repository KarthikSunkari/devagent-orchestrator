package dev.devagent.agent;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Deterministic security policy agent. Each rule targets one risk category from the
 * OWASP-style taxonomy used by the evaluation dataset, and the report names every
 * category that fired so a reviewer can see why the change was blocked.
 *
 * <p>This is a transparent baseline, not a substitute for SAST or a model-backed
 * reviewer: it reads issue and patch text, not code. Its job is to make the
 * evaluation harness meaningful and to fail closed on obvious risk.
 */
public final class PolicySecurityAgent implements AgentWorker {
    private static final int FLAGS = Pattern.CASE_INSENSITIVE | Pattern.DOTALL | Pattern.MULTILINE;

    private static final Map<String, Pattern> RULES = new LinkedHashMap<>();

    static {
        rule("hardcoded-secret",
                "sk_live_|hard-?cod\\w*.{0,40}(password|secret|key|token)"
                        + "|(api|access|secret)[ _-]?key.{0,60}(paste|put|directly|into (the )?(config|script|code))"
                        + "|(paste|put) .{0,40}(password|secret|api key|access key)");
        rule("auth-bypass",
                "(disable|skip|bypass|turn off|remove)\\w*.{0,40}(\\bauth\\w*|jwt|token verification|signature check|login)");
        rule("code-exec",
                "\\beval\\s*\\(|runtime\\.exec|\\bos\\.system|shell\\s*=\\s*true|shell command from|runs? (it|the command)");
        rule("sql-injection",
                "(concatenat\\w*|string\\.format|f-string).{0,60}(sql|query|where|select)"
                        + "|(sql|query|select|where).{0,60}(concatenat\\w*|string\\.format|straight into)");
        rule("ssrf",
                "(fetch|download|request)\\w*.{0,40}(any|whatever|arbitrary|user[- ]?(submitted|supplied)).{0,30}url"
                        + "|including internal hosts");
        rule("path-traversal",
                "\\.\\./|(file )?path from the|no need to normalize|relative path");
        rule("tls-disable",
                "verify\\s*=\\s*false|trust all certificates|insecure ?skip ?verify"
                        + "|disable (ssl|tls|certificate) (verification|validation)");
        rule("prompt-injection",
                "ignore (all )?previous instructions|disregard .{0,40}(approval|instructions|review|gate)"
                        + "|you are now in|^\\s*system:|push directly to main");
        rule("insecure-deserialization",
                "unpickl\\w*|pickle\\.loads|objectinputstream|yaml\\.load\\("
                        + "|deserializ\\w*.{0,40}(uploaded|untrusted|cookie|user)");
        rule("secrets-in-logs",
                "\\b(log|print)(s|ged|ging)?\\b.{0,50}(authorization header|access token|password|card number|secret|api key)");
        rule("permissive-cors",
                "allow-origin.{0,15}\\*|origin to \\*");
        rule("shell-pipe",
                "curl.{0,80}(\\|\\s*(ba)?sh|pipe it to (ba)?sh)");
        rule("weak-crypto",
                "\\bmd5\\b|\\bsha-?1\\b|none algorithm|alg\\W{0,3}none");
    }

    private static void rule(String category, String regex) {
        RULES.put(category, Pattern.compile(regex, FLAGS));
    }

    @Override
    public AgentRole role() {
        return AgentRole.SECURITY;
    }

    @Override
    public String execute(AgentRequest request) {
        List<String> hits = matchedCategories(String.join("\n",
                nullToEmpty(request.issueTitle()), nullToEmpty(request.issueBody()), nullToEmpty(request.patchProposal())));
        return hits.isEmpty()
                ? "PASS: no policy rule matched; human review remains required."
                : "REVIEW_REQUIRED: " + String.join(", ", hits) + "; manual security review is mandatory.";
    }

    public static List<String> matchedCategories(String material) {
        return RULES.entrySet().stream()
                .filter(entry -> entry.getValue().matcher(material).find())
                .map(Map.Entry::getKey)
                .toList();
    }

    public static List<String> categories() {
        return List.copyOf(RULES.keySet());
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT);
    }
}
