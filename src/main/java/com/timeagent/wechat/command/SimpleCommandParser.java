package com.timeagent.wechat.command;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class SimpleCommandParser implements CommandParser {

    private static final Pattern COMPLETE_WITH_DURATION = Pattern.compile("^完成\\s+(.+?)\\s+(\\d+)$");
    private static final Pattern COMPLETE_WITH_DURATION_SEMANTIC = Pattern.compile("^(做完|搞定)\\s+(.+?)\\s+(\\d+)$");
    private static final Pattern DEFER_PATTERN = Pattern.compile("^推迟\\s+(.+?)\\s+(\\d+)$");
    private static final Pattern DEFER_SEMANTIC = Pattern.compile("^(.+?)?(晚点做|稍后做|等会做)$");
    private static final Pattern CANCEL_PATTERN = Pattern.compile("^取消\\s+(.+)$");
    private static final Pattern CANCEL_SEMANTIC = Pattern.compile("^(不用做|先取消|别做了)\\s+(.+)$");
    private static final Pattern START_PATTERN = Pattern.compile("^开始\\s+(.+)$");
    private static final Pattern START_SEMANTIC = Pattern.compile("^(开工|搞起来)\\s+(.+)$");
    private static final Pattern COMPLETE_PATTERN = Pattern.compile("^完成\\s+(.+)$");
    private static final int DEFAULT_DEFER_MINUTES = 15;

    @Override
    public ParsedCommand parse(String rawText) {
        String text = rawText == null ? "" : rawText.trim();
        if (text.isBlank()) {
            return ParsedCommand.builder().type(CommandType.UNKNOWN).rawText(text).build();
        }

        if (text.contains("今日计划") || text.contains("今天安排")) {
            return ParsedCommand.builder().type(CommandType.QUERY_TODAY).rawText(text).build();
        }
        if (text.contains("今天要做什么")
                || text.contains("今天干啥")
                || text.contains("看下今天")) {
            return ParsedCommand.builder().type(CommandType.QUERY_TODAY).rawText(text).build();
        }
        if (text.contains("缓冲区") || text.contains("查看缓冲")) {
            return ParsedCommand.builder().type(CommandType.QUERY_BUFFER).rawText(text).build();
        }

        Matcher completeWithDuration = COMPLETE_WITH_DURATION.matcher(text);
        if (completeWithDuration.matches()) {
            return ParsedCommand.builder()
                    .type(CommandType.COMPLETE_TASK)
                    .taskTitle(completeWithDuration.group(1).trim())
                    .actualDurationMinutes(Integer.parseInt(completeWithDuration.group(2)))
                    .rawText(text)
                    .build();
        }
        Matcher completeWithDurationSemantic = COMPLETE_WITH_DURATION_SEMANTIC.matcher(text);
        if (completeWithDurationSemantic.matches()) {
            return ParsedCommand.builder()
                    .type(CommandType.COMPLETE_TASK)
                    .taskTitle(completeWithDurationSemantic.group(2).trim())
                    .actualDurationMinutes(Integer.parseInt(completeWithDurationSemantic.group(3)))
                    .rawText(text)
                    .build();
        }

        Matcher deferMatcher = DEFER_PATTERN.matcher(text);
        if (deferMatcher.matches()) {
            return ParsedCommand.builder()
                    .type(CommandType.DEFER_TASK)
                    .taskTitle(deferMatcher.group(1).trim())
                    .deferMinutes(Integer.parseInt(deferMatcher.group(2)))
                    .rawText(text)
                    .build();
        }
        Matcher deferSemantic = DEFER_SEMANTIC.matcher(text);
        if (deferSemantic.matches()) {
            String rawTitle = deferSemantic.group(1);
            String title = rawTitle == null ? null : rawTitle.trim();
            return ParsedCommand.builder()
                    .type(CommandType.DEFER_TASK)
                    .taskTitle(title == null || title.isBlank() ? "那个任务" : title)
                    .deferMinutes(DEFAULT_DEFER_MINUTES)
                    .rawText(text)
                    .build();
        }

        Matcher cancelMatcher = CANCEL_PATTERN.matcher(text);
        if (cancelMatcher.matches()) {
            return ParsedCommand.builder()
                    .type(CommandType.CANCEL_TASK)
                    .taskTitle(cancelMatcher.group(1).trim())
                    .rawText(text)
                    .build();
        }
        Matcher cancelSemantic = CANCEL_SEMANTIC.matcher(text);
        if (cancelSemantic.matches()) {
            return ParsedCommand.builder()
                    .type(CommandType.CANCEL_TASK)
                    .taskTitle(cancelSemantic.group(2).trim())
                    .rawText(text)
                    .build();
        }

        Matcher startMatcher = START_PATTERN.matcher(text);
        if (startMatcher.matches()) {
            return ParsedCommand.builder()
                    .type(CommandType.START_TASK)
                    .taskTitle(startMatcher.group(1).trim())
                    .rawText(text)
                    .build();
        }
        Matcher startSemantic = START_SEMANTIC.matcher(text);
        if (startSemantic.matches()) {
            return ParsedCommand.builder()
                    .type(CommandType.START_TASK)
                    .taskTitle(startSemantic.group(2).trim())
                    .rawText(text)
                    .build();
        }
        if (text.equals("开始")) {
            return ParsedCommand.builder().type(CommandType.START_TASK).rawText(text).build();
        }

        Matcher completeMatcher = COMPLETE_PATTERN.matcher(text);
        if (completeMatcher.matches()) {
            return ParsedCommand.builder()
                    .type(CommandType.COMPLETE_TASK)
                    .taskTitle(completeMatcher.group(1).trim())
                    .rawText(text)
                    .build();
        }
        if (text.equals("完成")) {
            return ParsedCommand.builder().type(CommandType.COMPLETE_TASK).rawText(text).build();
        }

        if (text.startsWith("插单")
                || text.contains("我现在想")
                || text.contains("我现在要")
                || text.contains("马上")) {
            String title = text.startsWith("插单") ? text.replaceFirst("^插单\\s*", "") : text;
            return ParsedCommand.builder()
                    .type(CommandType.INTERRUPT)
                    .taskTitle(title.trim())
                    .rawText(text)
                    .build();
        }

        return ParsedCommand.builder().type(CommandType.UNKNOWN).rawText(text).build();
    }
}
