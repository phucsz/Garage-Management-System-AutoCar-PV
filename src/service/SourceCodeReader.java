package service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class SourceCodeReader {
	private static final int MAX_CANDIDATES = 24;
	private static final int MAX_FILES = 4;
	private static final int MAX_FILE_CHARS = 5_000;
	private static final int MAX_CONTEXT_CHARS = 14_000;
	private static final Pattern SENSITIVE_CONTENT = Pattern.compile(
			"(?i).*(api.?key|password|matkhau|secret|credential|jdbc:|connectionstring).*");

	private final Path sourceRoot;

	public SourceCodeReader(Path sourceRoot) {
		this.sourceRoot = sourceRoot;
	}

	public String readRelevant(String question, String role, Set<String> topics) throws IOException {
		if (sourceRoot == null || !Files.isDirectory(sourceRoot) || role == null || topics.isEmpty()) {
			return "";
		}

		List<Path> files;
		try (Stream<Path> paths = Files.walk(sourceRoot)) {
			files = paths.filter(Files::isRegularFile)
					.filter(path -> path.toString().endsWith(".java"))
					.filter(path -> !isExcluded(path))
					.filter(path -> isAllowedForTopics(path.getFileName().toString(), role, topics))
					.sorted(Comparator.comparing(path -> path.getFileName().toString()))
					.limit(MAX_CANDIDATES)
					.collect(Collectors.toList());
		}

		String normalizedQuestion = normalize(question);
		List<SourceCandidate> candidates = new ArrayList<>();
		for (Path file : files) {
			long size = Files.size(file);
			if (size > 128_000) {
				continue;
			}
			String content = Files.readString(file, StandardCharsets.UTF_8);
			int rank = calculateRelevance(sourceRoot.relativize(file).toString(), file.getFileName().toString(),
					content, normalizedQuestion);
			if (rank > 0) {
				candidates.add(new SourceCandidate(file, content, rank));
			}
		}

		candidates.sort(Comparator.comparingInt((SourceCandidate candidate) -> candidate.rank).reversed()
				.thenComparing(candidate -> candidate.path.getFileName().toString()));

		StringBuilder result = new StringBuilder();
		for (SourceCandidate candidate : candidates) {
			if (candidates.size() > 1 && candidate.rank == 0) {
				continue;
			}
			String safeContent = redactSensitiveLines(candidate.content);
			if (safeContent.isBlank()) {
				continue;
			}
			String relativePath = sourceRoot.relativize(candidate.path).toString().replace('\\', '/');
			String block = "\n--- " + relativePath + " ---\n" + safeContent;
			if (result.length() + block.length() > MAX_CONTEXT_CHARS) {
				break;
			}
			result.append(block);
			if (countFiles(result) >= MAX_FILES) {
				break;
			}
		}
		return result.toString().trim();
	}

	private boolean isExcluded(Path path) {
		String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
		String relative = sourceRoot.relativize(path).toString().toLowerCase(Locale.ROOT);
		return relative.contains("connectdb") || relative.contains("config")
				|| relative.contains("secret") || relative.contains("credential")
				|| relative.contains("password") || relative.contains("apikey")
				|| name.contains("connectdb") || name.contains("config")
				|| name.contains("credential") || name.contains("secret")
				|| name.contains("password") || name.contains("taikhoan")
				|| name.contains("dangnhap") || name.equals("aiservice.java");
	}

	private boolean isAllowedForTopics(String fileName, String role, Set<String> topics) {
		String name = normalize(fileName);
		for (String topic : topics) {
			for (String prefix : allowedPrefixes(role, topic)) {
				String normalizedPrefix = normalize(prefix);
				if (normalizedPrefix.endsWith(".java") ? name.equals(normalizedPrefix)
						: name.startsWith(normalizedPrefix)) {
					return true;
				}
			}
		}
		return false;
	}

	private List<String> allowedPrefixes(String role, String topic) {
		if ("QUANLY".equals(role)) {
			if ("assignment".equals(topic)) {
				return prefixes("PhanCongCongViec", "NhanVien", "PhieuTiepNhan");
			}
			if ("warehouse-approval".equals(topic)) {
				return prefixes("DuyetYeuCauXuatKho", "PhieuYeuCauXuatKho", "ChiTietYeuCauXuatKho",
						"ChiTietPhuTung", "PhuTung", "LoPhuTung");
			}
			if ("inventory".equals(topic)) {
				return prefixes("PhuTung", "LoPhuTung", "DanhMucPhuTung", "QuanLyPhuTung",
						"ChiTietPhuTung", "NhapKho", "PhieuNhapKho");
			}
			if ("services-admin".equals(topic)) {
				return prefixes("DichVu", "HangMucKiemTra");
			}
			if ("employee-admin".equals(topic)) {
				return prefixes("NhanVien", "VaiTro");
			}
			if ("promotions-admin".equals(topic)) {
				return prefixes("ChuongTrinhKhuyenMai", "KhuyenMai");
			}
		} else if ("TIEPNHANVIEN".equals(role)) {
			if ("reception".equals(topic)) {
				return prefixes("LapPhieuTiepNhan", "PhieuTiepNhan", "ChiTietHangMuc", "HangMucKiemTra");
			}
			if ("customer-vehicle".equals(topic)) {
				return prefixes("KhachHang", "Xe", "KhachHangVaXe");
			}
		} else if ("KYTHUATVIEN".equals(role)) {
			if ("assigned-work".equals(topic)) {
				return prefixes("DanhSachCongViec", "PhieuTiepNhan", "PhieuSuaChua");
			}
			if ("repair".equals(topic)) {
				return prefixes("LapPhieuSuaChua", "PhieuSuaChua", "ChiTietDichVu",
						"ChiTietPhuTung", "HangMucKiemTra", "DichVu.java", "PhuTung.java");
			}
			if ("parts-request".equals(topic)) {
				return prefixes("TheoDoiCongViec", "PhieuYeuCauXuatKho", "ChiTietYeuCauXuatKho",
						"ChiTietPhuTung", "PhieuSuaChua");
			}
		} else if ("THUNGAN".equals(role)
				&& ("invoice-list".equals(topic) || "payment".equals(topic))) {
			return prefixes("DanhSachHoaDon", "ThanhToanHoaDon", "HoaDon", "ChuongTrinhKhuyenMai",
					"ChiTietDichVu", "ChiTietPhuTung", "PhieuSuaChua");
		}
		return prefixes();
	}

	private List<String> prefixes(String... values) {
		return java.util.Arrays.asList(values);
	}

	private int calculateRelevance(String relativePath, String fileName, String content, String normalizedQuestion) {
		String normalizedName = normalize(fileName);
		String normalizedPath = normalize(relativePath);
		int rank = normalizedQuestion.contains(normalizedName.replace(".java", "")) ? 100 : 0;
		for (String token : identifierTokens(normalizedQuestion)) {
			if (token.length() >= 4 && normalizedName.contains(token)) {
				rank += 8;
			}
			if (token.length() >= 4 && normalizedPath.contains(token)) {
				rank += 4;
			}
			if (token.length() >= 5 && normalize(content).contains(token)) {
				rank += 1;
			}
		}
		if (normalizedQuestion.matches(".*\\bdao\\b.*")
				&& (normalizedPath.startsWith("dao ") || normalizedPath.contains(" dao "))) {
			rank += 12;
		}
		if (normalizedQuestion.matches(".*\\bbus\\b.*")
				&& (normalizedPath.startsWith("business ") || normalizedPath.contains(" business "))) {
			rank += 12;
		}
		if (normalizedQuestion.matches(".*\\bgui\\b.*")
				&& (normalizedPath.startsWith("gui ") || normalizedPath.contains(" gui "))) {
			rank += 12;
		}
		if (normalizedQuestion.matches(".*\\bentity\\b.*")
				&& (normalizedPath.startsWith("entity ") || normalizedPath.contains(" entity "))) {
			rank += 12;
		}
		return rank;
	}

	private Set<String> identifierTokens(String text) {
		Set<String> tokens = new HashSet<>();
		for (String token : text.split("\\s+")) {
			if (!token.isBlank()) {
				tokens.add(token);
			}
		}
		return tokens;
	}

	private String redactSensitiveLines(String content) {
		StringBuilder safe = new StringBuilder();
		for (String line : content.split("\\R")) {
			if (SENSITIVE_CONTENT.matcher(line).matches()) {
				continue;
			}
			if (safe.length() + line.length() + 1 > MAX_FILE_CHARS) {
				safe.append("\n[Phần mã nguồn còn lại đã được lược bỏ do giới hạn ngữ cảnh.]\n");
				break;
			}
			safe.append(line).append('\n');
		}
		return safe.toString().trim();
	}

	private int countFiles(StringBuilder context) {
		int count = 0;
		int position = 0;
		while ((position = context.indexOf("\n--- ", position)) >= 0) {
			count++;
			position += 5;
		}
		return count;
	}

	private static String normalize(String text) {
		String lower = text == null ? "" : text.toLowerCase(Locale.ROOT).replace('đ', 'd');
		return Normalizer.normalize(lower, Normalizer.Form.NFD)
				.replaceAll("\\p{M}+", "")
				.replaceAll("[^a-z0-9.]+", " ")
				.trim();
	}

	private static final class SourceCandidate {
		private final Path path;
		private final String content;
		private final int rank;

		private SourceCandidate(Path path, String content, int rank) {
			this.path = path;
			this.content = content;
			this.rank = rank;
		}
	}
}
