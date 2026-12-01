package net.moonlightflower.wc3libs.txt.app.jass;

import net.moonlightflower.wc3libs.antlr.JassLexer;
import net.moonlightflower.wc3libs.antlr.LightJassParser;
import net.moonlightflower.wc3libs.txt.UTF8;
import org.antlr.v4.runtime.*;
import org.antlr.v4.runtime.atn.PredictionMode;
import org.antlr.v4.runtime.misc.ParseCancellationException;

import javax.annotation.Nonnull;
import java.io.*;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public class LightJass {
	public final static File GAME_PATH = new File("war3map.j");

	private List<Token> _tokens;

	public List<Token> getTokens() {
		return _tokens;
	}

	private LightJassParser.RootContext _rootContext;

	public LightJassParser.RootContext getRootContext() {
		if (_rootContext == null) {
			_rootContext = parseRoot();
		}

		return _rootContext;
	}

	private LightJassParser.RootContext parseRoot() {
		CommonTokenStream tokenStream = new CommonTokenStream(new ListTokenSource(_tokens));
		LightJassParser fastParser = new LightJassParser(tokenStream);
		fastParser.getInterpreter().setPredictionMode(PredictionMode.SLL);
		fastParser.setErrorHandler(new BailErrorStrategy());
		fastParser.removeErrorListeners();

		try {
			LightJassParser.RootContext root = fastParser.root();
			// The root grammar can accept a prefix without reporting an error.
			if (fastParser.getCurrentToken().getType() == Token.EOF) return root;
		} catch (ParseCancellationException ignored) {
			// Some inputs require full context. Report errors only on that pass.
		}

		tokenStream.seek(0);
		return new LightJassParser(tokenStream).root();
	}

	@Override
	public String toString() {
		return _rootContext.toString();
	}

	@Nonnull
	private static List<Token> stripComments(@Nonnull List<Token> tokens) {
		List<Token> newTokens = new ArrayList<>();
		boolean inNewlines = false;

		for (Token token : tokens) {
			int type = token.getType();
			if (type == JassLexer.COMMENT_SINGLE) continue;

			if (type == JassLexer.COMMENT_BLOCK || type == JassLexer.NEW_LINES) {
				if (!inNewlines) {
					// A block comment contributes a line break. Consecutive breaks collapse to the first token.
					newTokens.add(type == JassLexer.COMMENT_BLOCK
						? CommonTokenFactory.DEFAULT.create(JassLexer.NEW_LINES, "\n")
						: token);
				}
				inNewlines = true;
			} else {
				newTokens.add(token);
				inNewlines = false;
			}
		}

		return newTokens;
	}

	public static LightJassParser transform(@Nonnull String input) {
		CharStream antlrStream = CharStreams.fromString(input);

		Lexer lexer = new JassLexer(antlrStream);

		CommonTokenStream tokenStream = new CommonTokenStream(lexer);

		tokenStream.fill();

		//List<Token> tokens = new ArrayList<>(tokenStream.getTokens());

		//_tokens = stripComments(tokens);

		//TokenStream tokenStream = new CommonTokenStream(new ListTokenSource(_tokens));

		LightJassParser parser = new LightJassParser(tokenStream);

		return parser;
	}

	private void read(@Nonnull InputStream inStream) throws IOException {
		String input = UTF8.readWithoutBom(inStream);

		CharStream antlrStream = CharStreams.fromString(input);

		Lexer lexer = new JassLexer(antlrStream);

		CommonTokenStream tokenStream = new CommonTokenStream(lexer);

		tokenStream.fill();

		_tokens = stripComments(tokenStream.getTokens());

		/*for (Token token : _tokens) {
			System.out.println(JassLexer.VOCABULARY.getSymbolicName(token.getType()) + " -> " + token.getText());
		}*/
	}

	public LightJass(@Nonnull InputStream inStream) throws IOException {
		read(inStream);
	}

	public LightJass(@Nonnull File file) throws IOException {
		InputStream inStream = Files.newInputStream(file.toPath());

		read(inStream);

		inStream.close();
	}

	public LightJass(@Nonnull String s) {
		try {
			InputStream inStream = new ByteArrayInputStream(s.getBytes());

			read(inStream);

			inStream.close();
		} catch (IOException e) {
			throw new RuntimeException(e);
		}
	}

	public LightJass() {
		_rootContext = new LightJassParser.RootContext(null, -1);
	}
}
