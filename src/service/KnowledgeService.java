package service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public class KnowledgeService {
	private static final int MAX_CONTEXT_CHARS = 9_000;
	private static final Pattern SECTION_MARKER = Pattern.compile(
			"<!-- chatbot-role:([A-Z]+) topics:([a-z0-9, -]+) -->");

	private final Path knowledgeDirectory;
	private String indexedRole;
	private Map<String, List<KnowledgeSection>> sectionsByTopic = Map.of();

	public KnowledgeService(Path knowledgeDirectory) {
		this.knowledgeDirectory = knowledgeDirectory;
	}

	public synchronized String getRelevantContext(String role, Set<String> topics) throws IOException {
		if (knowledgeDirectory == null || !Files.isDirectory(knowledgeDirectory) || role == null || topics.isEmpty()) {
			return "";
		}
		if (!role.equals(indexedRole)) {
			sectionsByTopic = readRoleSections(role);
			indexedRole = role;
		}

		StringBuilder context = new StringBuilder();
		for (String topic : topics) {
			for (KnowledgeSection section : sectionsByTopic.getOrDefault(topic, List.of())) {
				String block = "\n--- " + section.fileName + " ---\n" + section.content;
				if (context.length() + block.length() <= MAX_CONTEXT_CHARS) {
					context.append(block);
				}
				if (context.length() >= MAX_CONTEXT_CHARS) {
					return context.toString().trim();
				}
			}
		}
		for (KnowledgeSection section : sectionsByTopic.getOrDefault("all", List.of())) {
			String block = "\n--- " + section.fileName + " ---\n" + section.content;
			if (context.length() + block.length() <= MAX_CONTEXT_CHARS) {
				context.append(block);
			}
		}
		return context.toString().trim();
	}

	public synchronized void clear() {
		indexedRole = null;
		sectionsByTopic = Map.of();
	}

	private Map<String, List<KnowledgeSection>> readRoleSections(String role) throws IOException {
		List<Path> documents = new ArrayList<>();
		try (Stream<Path> paths = Files.list(knowledgeDirectory)) {
			paths.filter(Files::isRegularFile)
					.filter(path -> path.getFileName().toString().endsWith(".md"))
					.sorted()
					.forEach(documents::add);
		}

		Map<String, List<KnowledgeSection>> result = new LinkedHashMap<>();
		for (Path document : documents) {
			String content = Files.readString(document, StandardCharsets.UTF_8);
			indexAuthorizedSections(result, document.getFileName().toString(), content, role);
		}
		Map<String, List<KnowledgeSection>> immutable = new HashMap<>();
		for (Map.Entry<String, List<KnowledgeSection>> entry : result.entrySet()) {
			immutable.put(entry.getKey(), List.copyOf(entry.getValue()));
		}
		return Map.copyOf(immutable);
	}

	private void indexAuthorizedSections(Map<String, List<KnowledgeSection>> index,
			String fileName, String document, String role) {
		String[] lines = document.split("\\R");
		String sectionRole = null;
		Set<String> sectionTopics = Set.of();
		StringBuilder section = new StringBuilder();

		for (String line : lines) {
			Matcher marker = SECTION_MARKER.matcher(line.trim());
			if (marker.matches()) {
				addAuthorizedSection(index, fileName, sectionRole, sectionTopics, section, role);
				sectionRole = marker.group(1);
				sectionTopics = java.util.Arrays.stream(marker.group(2).split(","))
						.map(String::trim).collect(java.util.stream.Collectors.toUnmodifiableSet());
				section.setLength(0);
			} else if (sectionRole != null) {
				section.append(line).append('\n');
			}
		}
		addAuthorizedSection(index, fileName, sectionRole, sectionTopics, section, role);
	}

	private void addAuthorizedSection(Map<String, List<KnowledgeSection>> index, String fileName,
			String sectionRole, Set<String> sectionTopics, StringBuilder section, String role) {
		if (!(role.equals(sectionRole) || "ALL".equals(sectionRole))) {
			return;
		}
		KnowledgeSection knowledgeSection = new KnowledgeSection(fileName, section.toString());
		for (String topic : sectionTopics) {
			index.computeIfAbsent(topic, ignored -> new ArrayList<>()).add(knowledgeSection);
		}
	}

	private static final class KnowledgeSection {
		private final String fileName;
		private final String content;

		private KnowledgeSection(String fileName, String content) {
			this.fileName = fileName;
			this.content = content;
		}
	}
}
