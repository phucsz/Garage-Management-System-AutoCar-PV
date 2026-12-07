package service;

import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class ProjectPaths {
	private ProjectPaths() {
	}

	public static Path findProjectRoot() {
		List<Path> starts = new ArrayList<>();
		starts.add(Path.of(System.getProperty("user.dir")));
		try {
			starts.add(Path.of(ProjectPaths.class.getProtectionDomain().getCodeSource().getLocation().toURI()));
		} catch (URISyntaxException | NullPointerException e) {
			// The working directory remains available as a fallback.
		}

		for (Path start : starts) {
			Path current = Files.isDirectory(start) ? start : start.getParent();
			while (current != null) {
				if (Files.isDirectory(current.resolve("src")) && Files.isRegularFile(current.resolve("pom.xml"))) {
					return current;
				}
				current = current.getParent();
			}
		}
		return null;
	}
}
