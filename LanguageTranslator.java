
import javax.swing.*;
import java.awt.*;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.regex.*;

public class LanguageTranslator extends JFrame {

    JTextArea inputArea, outputArea;
    JComboBox<String> sourceBox, targetBox;
    JButton translateButton;

    String[] languages = {
        "English", "Hindi", "French",
        "Spanish", "German", "Japanese", "Arabic"
    };

    String[] codes = {
        "en", "hi", "fr", "es", "de", "ja", "ar"
    };

    public LanguageTranslator() {

        setTitle("Language Translation Tool");
        setSize(600, 500);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel panel = new JPanel();
        panel.setLayout(new GridLayout(0, 1, 10, 10));

        panel.setBorder(
            BorderFactory.createEmptyBorder(20, 30, 20, 30)
        );

        // Heading
        JLabel heading = new JLabel("Language Translator");

        heading.setFont(
            new Font("Arial", Font.BOLD, 25)
        );

        heading.setHorizontalAlignment(JLabel.CENTER);

        // Language selection
        sourceBox = new JComboBox<>(languages);
        targetBox = new JComboBox<>(languages);

        targetBox.setSelectedItem("Hindi");

        JPanel languagePanel =
            new JPanel(new GridLayout(1, 2, 15, 5));

        JPanel sourcePanel = new JPanel(new BorderLayout());

        sourcePanel.add(
            new JLabel("Source Language"),
            BorderLayout.NORTH
        );

        sourcePanel.add(sourceBox, BorderLayout.CENTER);

        JPanel targetPanel = new JPanel(new BorderLayout());

        targetPanel.add(
            new JLabel("Target Language"),
            BorderLayout.NORTH
        );

        targetPanel.add(targetBox, BorderLayout.CENTER);

        languagePanel.add(sourcePanel);
        languagePanel.add(targetPanel);

        // Input area
        inputArea = new JTextArea(5, 30);
        inputArea.setLineWrap(true);
        inputArea.setWrapStyleWord(true);

        inputArea.setFont(
            new Font("Arial", Font.PLAIN, 15)
        );

        // Output area
        outputArea = new JTextArea(5, 30);
        outputArea.setLineWrap(true);
        outputArea.setWrapStyleWord(true);
        outputArea.setEditable(false);

        outputArea.setFont(
            new Font("Nirmala UI", Font.PLAIN, 16)
        );

        // Buttons
        translateButton = new JButton("Translate");

        JButton copyButton =
            new JButton("Copy Translation");

        translateButton.addActionListener(
            e -> translateText()
        );

        copyButton.addActionListener(e -> {

            String text = outputArea.getText();

            if (!text.isEmpty()
                    && !text.equals("Translating...")) {

                java.awt.datatransfer.StringSelection selection =
                    new java.awt.datatransfer.StringSelection(text);

                Toolkit.getDefaultToolkit()
                    .getSystemClipboard()
                    .setContents(selection, null);

                JOptionPane.showMessageDialog(
                    this,
                    "Translation copied successfully!"
                );
            }
        });

        // Add components
        panel.add(heading);
        panel.add(languagePanel);

        panel.add(new JLabel("Enter Text:"));
        panel.add(new JScrollPane(inputArea));

        panel.add(translateButton);

        panel.add(new JLabel("Translated Text:"));
        panel.add(new JScrollPane(outputArea));

        panel.add(copyButton);

        add(panel);
        setVisible(true);
    }

    // Get language code
    private String getCode(String language) {

        for (int i = 0; i < languages.length; i++) {

            if (languages[i].equals(language)) {
                return codes[i];
            }
        }

        return "en";
    }

    // Translation method
    private void translateText() {

        String text = inputArea.getText().trim();

        if (text.isEmpty()) {

            JOptionPane.showMessageDialog(
                this,
                "Please enter some text!"
            );

            return;
        }

        String source = getCode(
            (String) sourceBox.getSelectedItem()
        );

        String target = getCode(
            (String) targetBox.getSelectedItem()
        );

        if (source.equals(target)) {
            outputArea.setText(text);
            return;
        }

        translateButton.setEnabled(false);
        outputArea.setText("Translating...");

        new SwingWorker<String, Void>() {

            @Override
            protected String doInBackground() throws Exception {

                // Encode input text
                String encodedText = URLEncoder.encode(
                    text,
                    StandardCharsets.UTF_8
                );

                // Google translation endpoint
                String url =
                    "https://translate.googleapis.com/translate_a/single"
                    + "?client=gtx"
                    + "&sl=" + source
                    + "&tl=" + target
                    + "&dt=t"
                    + "&q=" + encodedText;

                HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(15))
                    .build();

                HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(30))
                    .header("User-Agent", "Mozilla/5.0")
                    .GET()
                    .build();

                HttpResponse<String> response = client.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
                );

                if (response.statusCode() != 200) {

                    throw new Exception(
                        "API request failed. Status: "
                        + response.statusCode()
                    );
                }

                String json = response.body();

                // Extract translated text segments
                Pattern pattern = Pattern.compile(
                    "\\[\\s*\"((?:\\\\.|[^\"\\\\])*)\"\\s*,\\s*\""
                );

                Matcher matcher = pattern.matcher(json);

                StringBuilder translated = new StringBuilder();

                while (matcher.find()) {

                    translated.append(
                        unescapeJson(matcher.group(1))
                    );
                }

                if (translated.length() == 0) {

                    throw new Exception(
                        "Translation not found."
                    );
                }

                return translated.toString();
            }

            @Override
            protected void done() {

                try {

                    outputArea.setText(get());

                } catch (Exception ex) {

                    outputArea.setText(
                        "Translation failed: "
                        + ex.getMessage()
                    );

                } finally {

                    translateButton.setEnabled(true);
                }
            }

        }.execute();
    }

    // Decode JSON Unicode characters
    private String unescapeJson(String text) {

        StringBuilder result = new StringBuilder();

        for (int i = 0; i < text.length(); i++) {

            char ch = text.charAt(i);

            if (ch == '\\' && i + 1 < text.length()) {

                char next = text.charAt(i + 1);

                switch (next) {

                    case 'u':

                        if (i + 5 < text.length()) {

                            String hex =
                                text.substring(i + 2, i + 6);

                            result.append(
                                (char) Integer.parseInt(hex, 16)
                            );

                            i += 5;
                        }

                        break;

                    case 'n':
                        result.append('\n');
                        i++;
                        break;

                    case 'r':
                        result.append('\r');
                        i++;
                        break;

                    case 't':
                        result.append('\t');
                        i++;
                        break;

                    case 'b':
                        result.append('\b');
                        i++;
                        break;

                    case 'f':
                        result.append('\f');
                        i++;
                        break;

                    case '"':
                        result.append('"');
                        i++;
                        break;

                    case '\\':
                        result.append('\\');
                        i++;
                        break;

                    case '/':
                        result.append('/');
                        i++;
                        break;

                    default:
                        result.append(ch);
                }

            } else {

                result.append(ch);
            }
        }

        return result.toString();
    }

    // Main method
    public static void main(String[] args) {

        SwingUtilities.invokeLater(
            () -> new LanguageTranslator()
        );
    }
}
