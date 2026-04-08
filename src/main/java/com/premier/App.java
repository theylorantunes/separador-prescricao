package com.premier;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.text.PDFTextStripper;

import javax.swing.JFileChooser;
import javax.swing.UIManager;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class App {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }

        System.out.println("Iniciando interface gráfica...");

        // janela para o pdf de origem
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Selecione o arquivo PDF das Prescrições");
        // trava para o usuário so conseguir selecionar arquivos .pdf
        fileChooser.setFileFilter(new FileNameExtensionFilter("Arquivos PDF (*.pdf)", "pdf"));
        fileChooser.setAcceptAllFileFilterUsed(false); 

        // Abre a janela e aguarda a ação do usuário
        int userSelection = fileChooser.showOpenDialog(null);

        if (userSelection != JFileChooser.APPROVE_OPTION) {
            System.out.println("Operação cancelada. Nenhum arquivo selecionado.");
            return;
        }

        File arquivoPdf = fileChooser.getSelectedFile();
        System.out.println("Arquivo selecionado: " + arquivoPdf.getName());

        // janela para escolher a pasta de destino
        JFileChooser folderChooser = new JFileChooser();
        folderChooser.setDialogTitle("Selecione a pasta para salvar os PDFs separados");
        // trava para selecionar APENAS pastas
        folderChooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY); 
        folderChooser.setAcceptAllFileFilterUsed(false);
        folderChooser.setCurrentDirectory(arquivoPdf.getParentFile());

        int folderSelection = folderChooser.showSaveDialog(null);

        if (folderSelection != JFileChooser.APPROVE_OPTION) {
            System.out.println("Operação cancelada. Nenhuma pasta de destino selecionada.");
            return;
        }

        File pastaDestinoBase = folderChooser.getSelectedFile();
        System.out.println("Pasta de destino selecionada: " + pastaDestinoBase.getAbsolutePath());

        // processa o PDF e salva os arquivos separados
        System.out.println("Iniciando a separação... Por favor, aguarde.");
        processarPdf(arquivoPdf, pastaDestinoBase);
    }

    private static void processarPdf(File arquivoOrigem, File pastaDestinoBase) {
        // cria pasta "PDFs_SEPARADOS" dentro da pasta escolhida, se ela não existir
        File pastaDestino = new File(pastaDestinoBase, "PDFs_SEPARADOS");
        if (!pastaDestino.exists()) {
            pastaDestino.mkdirs();
        }

        try (PDDocument document = PDDocument.load(arquivoOrigem)) {
            PDFTextStripper stripper = new PDFTextStripper();
            List<PDPage> paginasAcumuladas = new ArrayList<>();
            String idAtual = "";

            Pattern patternPagina = Pattern.compile("P[áa]gina:(\\d+)/(\\d+)", Pattern.CASE_INSENSITIVE);
            Pattern patternId = Pattern.compile("Prescri[çc][ãa]o M[éee]dica N[ºo]:\\s*(\\d+)", Pattern.CASE_INSENSITIVE);

            int totalPages = document.getNumberOfPages();

            for (int i = 1; i <= totalPages; i++) {
                PDPage page = document.getPage(i - 1);
                paginasAcumuladas.add(page);

                stripper.setStartPage(i);
                stripper.setEndPage(i);
                
                String textoPuro = stripper.getText(document);
                String textoLimpo = textoPuro.replaceAll("\\s+", ""); 

                if (paginasAcumuladas.size() == 1) {
                    Matcher matcherId = patternId.matcher(textoPuro);
                    if (matcherId.find()) {
                        idAtual = matcherId.group(1);
                    } else {
                        idAtual = "Lote_" + i;
                    }
                }

                Matcher matcherPagina = patternPagina.matcher(textoLimpo);
                if (matcherPagina.find()) {
                    String atual = matcherPagina.group(1);
                    String total = matcherPagina.group(2);

                    if (atual.equals(total)) {
                        String nomeFinal = "Prescricao_Medica_" + idAtual + ".pdf";
                        File arquivoDestino = new File(pastaDestino, nomeFinal);

                        try (PDDocument novoDoc = new PDDocument()) {
                            for (PDPage p : paginasAcumuladas) {
                                novoDoc.importPage(p);
                            }
                            novoDoc.save(arquivoDestino);
                        }

                        System.out.println("Finalizado: " + nomeFinal + " (" + paginasAcumuladas.size() + " pgs)");
                        paginasAcumuladas.clear(); 
                    }
                }
            }

            System.out.println("\n Processo concluído! Os arquivos estão na pasta: " + pastaDestino.getAbsolutePath());

            // abre o explorer na pasta de destino
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(pastaDestino);
            }

        } catch (IOException e) {
            System.out.println("Erro técnico ao manipular o PDF: " + e.getMessage());
            e.printStackTrace();
        }
    }
}