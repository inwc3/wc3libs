package net.moonlightflower.wc3libs.txt;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Vector;

public class UTF8 {
	public static String BOM = "\uFEFF";

	private final Vector<String> _lines = new Vector<>();
	private final Iterator<String> _linesItr;
	
	public String readLine() {
		if (!_linesItr.hasNext()) {
			return null;
		}
		
		return _linesItr.next();
	}

	public String readAll(boolean addLineSeparator) {
		StringBuilder sb = new StringBuilder();
		String line = readLine();

		if (line == null) return null;

		sb.append(line);

		while ((line = readLine()) != null) {
			if (addLineSeparator) sb.append(System.lineSeparator());
			sb.append(line);
		}

		return sb.toString();
	}

	public String readAll() {
		StringBuilder sb = new StringBuilder();
		String line = readLine();
		
		if (line == null) return null;
		
		sb.append(line);
		
		while ((line = readLine()) != null) {
			sb.append(System.lineSeparator());
			sb.append(line);
		}
		
		return sb.toString();
	}

	private List<String> readLines(String s, boolean includeLineEnding) {
		List<String> ret = new ArrayList<>();
		int start = 0;
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			if (c != '\r' && c != '\n') continue;

			int contentEnd = i;
			if (c == '\r' && i + 1 < s.length() && s.charAt(i + 1) == '\n') i++;
			ret.add(s.substring(start, includeLineEnding ? i + 1 : contentEnd));
			start = i + 1;
		}
		if (start < s.length()) ret.add(s.substring(start));
		return ret;
	}

	private String inStreamToString(InputStream inStream) throws IOException {
		ByteArrayOutputStream os = new ByteArrayOutputStream();
		byte[] buf = new byte[4096];

		int length;

		while ((length = inStream.read(buf)) != -1) {
			os.write(buf, 0, length);
		}

		return new String(os.toByteArray(), StandardCharsets.UTF_8);
	}

	/** Reads complete source text as one string, retaining its original line endings and removing its leading BOM. */
	@Nullable
	public static String readWithoutBom(@Nonnull InputStream inStream) throws IOException {
		String text = new String(inStream.readAllBytes(), StandardCharsets.UTF_8);
		if (text.isEmpty()) return null;
		return text.startsWith(BOM) ? text.substring(BOM.length()) : text;
	}

	public UTF8(@Nonnull InputStream inStream, boolean includeBOM, boolean includeLineEndings) throws IOException {
		String s = inStreamToString(inStream);

		List<String> lines = readLines(s, includeLineEndings);

		if (!includeBOM && !lines.isEmpty() && lines.get(0).startsWith(BOM)) lines.set(0, lines.get(0).substring(BOM.length()));

		_lines.addAll(lines);

		_linesItr = _lines.iterator();
	}

	public UTF8(@Nonnull InputStream inStream) throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inStream, StandardCharsets.UTF_8))) {

            String line = reader.readLine();

            if (line != null) {
                if (line.startsWith(BOM)) line = line.substring(BOM.length());

                _lines.addElement(line);

                while ((line = reader.readLine()) != null) {
                    _lines.add(line);
                }
            }
        }

        _linesItr = _lines.iterator();
	}
	
	public UTF8() {
		_linesItr = _lines.iterator();
	}
}
