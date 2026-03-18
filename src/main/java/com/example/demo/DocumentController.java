package com.example.demo;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.commonmark.node.Node;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import com.openai.models.ChatModel;
import com.openai.models.chat.completions.ChatCompletionCreateParams;

@Controller
public class DocumentController {

    private static final Logger logger = LoggerFactory.getLogger(DocumentController.class);

    // OpenAI クライアント（環境変数から初期化）
    private final OpenAIClient client = OpenAIOkHttpClient.fromEnv();

    // ファイル名をキー、マスク済みテキストを値として保持（スレッドセーフ）
    private final Map<String, String> fileMap = new ConcurrentHashMap<>();

    /**
     * トップ画面を返す
     */
    @GetMapping("/")
    public String index(Model model) {
        updateModel(model);
        return "index";
    }

    /**
     * 全ての資料をクリアする
     */
    @PostMapping("/clear")
    public String clear(Model model) {
        fileMap.clear();
        model.addAttribute("info", "全ての学習データを消去しました。");
        updateModel(model);
        return "index";
    }

    /**
     * PDF をアップロードしてテキスト抽出・マスキングして保持する
     */
    @PostMapping("/upload")
    public String upload(@RequestParam("files") MultipartFile[] files, Model model) {
        try {
            for (MultipartFile file : files) {
                if (file != null && !file.isEmpty()) {
                    String rawContent = extractTextFromPdf(file);
                    String maskedContent = maskSensitiveInfo(rawContent);
                    String fileName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "unknown";
                    fileMap.put(fileName, maskedContent);
                }
            }
            model.addAttribute("info", "資料を学習しました。個人情報等は自動でマスキングされました。");
        } catch (IOException e) {
            logger.error("PDF読み込みに失敗しました", e);
            model.addAttribute("error", "PDF読み込み失敗: " + e.getMessage());
        }
        updateModel(model);
        return "index";
    }

    /**
     * 指定した資料を削除する
     */
    @PostMapping("/delete-file")
    public String deleteFile(@RequestParam("fileName") String fileName, Model model) {
        fileMap.remove(fileName);
        model.addAttribute("info", "資料「" + fileName + "」を削除しました。");
        updateModel(model);
        return "index";
    }

    /**
     * 質問を受け取り、保持している全資料を結合してAIに送信し、Markdown->HTML変換して返す
     */
    @PostMapping("/ask")
    public String ask(@RequestParam("question") String question, Model model) {
        if (fileMap.isEmpty()) {
            model.addAttribute("error", "資料が読み込まれていません。");
            return "index";
        }

        try {
            // 全資料の内容を結合してコンテキストを作成
            String allContext = fileMap.values().stream().collect(Collectors.joining("\n\n"));

            String systemPrompt = "あなたは提供された複数の資料に基づき、正確に回答する専門家です。回答はMarkdown形式で行ってください。";
            String userPrompt = String.format("【学習済み資料一覧】\n%s\n\n【資料内容】\n%s\n\n【質問】\n%s",
                                              String.join(", ", fileMap.keySet()), allContext, question);

            ChatCompletionCreateParams params = ChatCompletionCreateParams.builder()
                    .model(ChatModel.GPT_4O)
                    .addSystemMessage(systemPrompt)
                    .addUserMessage(userPrompt)
                    .build();

            String rawResult = client.chat().completions().create(params)
                    .choices().get(0).message().content().orElse("");

            Parser parser = Parser.builder().build();
            Node document = parser.parse(rawResult);
            HtmlRenderer renderer = HtmlRenderer.builder().build();
            String htmlResult = renderer.render(document);

            model.addAttribute("result", htmlResult);
            model.addAttribute("question", question);

        } catch (Exception e) {
            logger.error("AI解析エラー", e);
            model.addAttribute("error", "AI解析エラー: " + e.getMessage());
        }

        updateModel(model);
        return "index";
    }

    /**
     * モデルの共通属性を更新する
     */
    private void updateModel(Model model) {
        model.addAttribute("fileNames", fileMap.keySet());
        model.addAttribute("isDocLoaded", !fileMap.isEmpty());
    }

    /**
     * PDF からテキスト抽出を行う
     */
    private String extractTextFromPdf(MultipartFile file) throws IOException {
        try (PDDocument document = Loader.loadPDF(file.getBytes())) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        }
    }

    /**
     * 簡易マスキング（メール・電話番号）
     */
    private String maskSensitiveInfo(String text) {
        if (text == null) {
            return "";
        }
        String emailPattern = "[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,6}";
        String phonePattern = "\\d{2,4}-\\d{2,4}-\\d{4}";
        return text.replaceAll(emailPattern, "[EMAIL_MASKED]")
                   .replaceAll(phonePattern, "[PHONE_MASKED]");
    }
}
