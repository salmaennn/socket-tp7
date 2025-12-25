import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;

public class ServeurGUI extends JFrame {
    private JTextArea zoneMessages;
    private JTextField champMessage, champPort;
    private JButton btnEnvoyer, btnDemarrer, btnArreter;
    private JLabel labelEtat;
    
    // Variables réseau
    private ServerSocket serverSocket;
    private Socket clientSocket;
    private BufferedReader in;
    private PrintWriter out;
    private boolean serveurActif = false;
    private Thread threadServeur;

    public ServeurGUI() {
        setTitle("Serveur - Chat TCP");
        setSize(450, 450);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        
        // Panel supérieur (contrôles)
        JPanel panelHaut = new JPanel(new BorderLayout());
        JPanel panelControles = new JPanel(new FlowLayout(FlowLayout.LEFT));
        
        // Contrôles
        JLabel labelPort = new JLabel("Port:");
        champPort = new JTextField("5000", 6);
        btnDemarrer = new JButton("Démarrer Serveur");
        btnArreter = new JButton("Arrêter Serveur");
        labelEtat = new JLabel("État: Arrêté");
        labelEtat.setForeground(Color.RED);
        
        panelControles.add(labelPort);
        panelControles.add(champPort);
        panelControles.add(btnDemarrer);
        panelControles.add(btnArreter);
        panelControles.add(labelEtat);
        
        panelHaut.add(panelControles, BorderLayout.NORTH);
        
        // Zone de messages
        zoneMessages = new JTextArea();
        zoneMessages.setEditable(false);
        zoneMessages.setBackground(new Color(245, 245, 245));
        JScrollPane scroll = new JScrollPane(zoneMessages);
        
        // Panel inférieur (envoi)
        JPanel panelBas = new JPanel(new BorderLayout());
        champMessage = new JTextField();
        btnEnvoyer = new JButton("Envoyer");
        
        // Initialisation des états
        btnArreter.setEnabled(false);
        btnEnvoyer.setEnabled(false);
        champMessage.setEnabled(false);
        
        panelBas.add(champMessage, BorderLayout.CENTER);
        panelBas.add(btnEnvoyer, BorderLayout.EAST);
        
        // Ajout à la fenêtre
        add(panelHaut, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(panelBas, BorderLayout.SOUTH);
        
        // Actions
        btnDemarrer.addActionListener(e -> demarrerServeur());
        btnArreter.addActionListener(e -> arreterServeur());
        btnEnvoyer.addActionListener(e -> envoyerMessage());
        champMessage.addActionListener(e -> envoyerMessage());
        
        // Fermeture propre
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                arreterServeur();
            }
        });
        
        setVisible(true);
    }

    private void demarrerServeur() {
        if (serveurActif) {
            zoneMessages.append("Serveur déjà démarré!\n");
            return;
        }
        
        try {
            int port = Integer.parseInt(champPort.getText().trim());
            if (port < 1 || port > 65535) {
                JOptionPane.showMessageDialog(this, "Port invalide (1-65535)");
                return;
            }
            
            serveurActif = true;
            
            threadServeur = new Thread(() -> {
                try {
                    serverSocket = new ServerSocket(port);
                    
                    SwingUtilities.invokeLater(() -> {
                        labelEtat.setText("État: En écoute sur port " + port);
                        labelEtat.setForeground(Color.BLUE);
                        btnDemarrer.setEnabled(false);
                        btnArreter.setEnabled(true);
                        champPort.setEnabled(false);
                        zoneMessages.append("=== Serveur démarré ===\n");
                        zoneMessages.append("En attente de connexion...\n");
                    });
                    
                    clientSocket = serverSocket.accept();
                    
                    SwingUtilities.invokeLater(() -> {
                        labelEtat.setText("État: Client connecté");
                        labelEtat.setForeground(Color.GREEN);
                        btnEnvoyer.setEnabled(true);
                        champMessage.setEnabled(true);
                        champMessage.requestFocus();
                        zoneMessages.append("Client connecté!\n");
                    });
                    
                    in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
                    out = new PrintWriter(clientSocket.getOutputStream(), true);
                    
                    // Réception des messages
                    String message;
                    while (serveurActif && (message = in.readLine()) != null) {
                        final String msg = message;
                        SwingUtilities.invokeLater(() -> {
                            zoneMessages.append("Client: " + msg + "\n");
                        });
                    }
                    
                } catch (SocketException e) {
                    // Fermeture normale
                } catch (Exception e) {
                    if (serveurActif) {
                        SwingUtilities.invokeLater(() -> {
                            zoneMessages.append("Erreur: " + e.getMessage() + "\n");
                        });
                    }
                } finally {
                    if (serveurActif) {
                        arreterServeur();
                    }
                }
            });
            
            threadServeur.start();
            
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Port invalide!");
            serveurActif = false;
        }
    }

    private void arreterServeur() {
        if (!serveurActif) return;
        
        int confirmation = JOptionPane.showConfirmDialog(this,
            "Voulez-vous vraiment arrêter le serveur?",
            "Confirmation",
            JOptionPane.YES_NO_OPTION);
        
        if (confirmation == JOptionPane.YES_OPTION) {
            serveurActif = false;
            
            try {
                if (out != null) out.close();
                if (in != null) in.close();
                if (clientSocket != null) clientSocket.close();
                if (serverSocket != null) serverSocket.close();
            } catch (IOException e) {
                // Ignorer
            }
            
            if (threadServeur != null) {
                threadServeur.interrupt();
            }
            
            labelEtat.setText("État: Arrêté");
            labelEtat.setForeground(Color.RED);
            btnDemarrer.setEnabled(true);
            btnArreter.setEnabled(false);
            btnEnvoyer.setEnabled(false);
            champMessage.setEnabled(false);
            champPort.setEnabled(true);
            
            zoneMessages.append("=== Serveur arrêté ===\n");
        }
    }

    private void envoyerMessage() {
        String message = champMessage.getText().trim();
        if (!message.isEmpty() && out != null) {
            zoneMessages.append("Serveur: " + message + "\n");
            out.println(message);
            champMessage.setText("");
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ServeurGUI());
    }
}