import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;

public class ClientGUI extends JFrame {
    private JTextArea zoneMessages;
    private JTextField champMessage, champServeur, champPort;
    private JButton btnEnvoyer, btnConnecter, btnDeconnecter;
    private JLabel labelEtat;
    
    // Variables réseau
    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private boolean connecte = false;
    private Thread threadReception;

    public ClientGUI() {
        setTitle("Client - Chat TCP");
        setSize(450, 450);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        
        // Panel supérieur (connexion)
        JPanel panelHaut = new JPanel(new BorderLayout());
        JPanel panelConnexion = new JPanel(new FlowLayout(FlowLayout.LEFT));
        
        // Contrôles de connexion
        JLabel labelServeur = new JLabel("Serveur:");
        champServeur = new JTextField("localhost", 10);
        JLabel labelPort = new JLabel("Port:");
        champPort = new JTextField("5000", 6);
        btnConnecter = new JButton("Se Connecter");
        btnDeconnecter = new JButton("Se Déconnecter");
        labelEtat = new JLabel("État: Déconnecté");
        labelEtat.setForeground(Color.RED);
        
        panelConnexion.add(labelServeur);
        panelConnexion.add(champServeur);
        panelConnexion.add(labelPort);
        panelConnexion.add(champPort);
        panelConnexion.add(btnConnecter);
        panelConnexion.add(btnDeconnecter);
        panelConnexion.add(labelEtat);
        
        panelHaut.add(panelConnexion, BorderLayout.NORTH);
        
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
        btnDeconnecter.setEnabled(false);
        btnEnvoyer.setEnabled(false);
        champMessage.setEnabled(false);
        
        panelBas.add(champMessage, BorderLayout.CENTER);
        panelBas.add(btnEnvoyer, BorderLayout.EAST);
        
        // Ajout à la fenêtre
        add(panelHaut, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(panelBas, BorderLayout.SOUTH);
        
        // Actions
        btnConnecter.addActionListener(e -> connecterServeur());
        btnDeconnecter.addActionListener(e -> deconnecterServeur());
        btnEnvoyer.addActionListener(e -> envoyerMessage());
        champMessage.addActionListener(e -> envoyerMessage());
        
        // Fermeture propre
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                deconnecterServeur();
            }
        });
        
        setVisible(true);
    }

    private void connecterServeur() {
        if (connecte) {
            zoneMessages.append("Déjà connecté!\n");
            return;
        }
        
        try {
            String serveur = champServeur.getText().trim();
            int port = Integer.parseInt(champPort.getText().trim());
            
            if (serveur.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Adresse serveur vide!");
                return;
            }
            
            zoneMessages.append("Connexion à " + serveur + ":" + port + "...\n");
            
            // Connexion avec timeout
            socket = new Socket();
            socket.connect(new InetSocketAddress(serveur, port), 5000);
            
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);
            
            connecte = true;
            
            // Mise à jour interface
            SwingUtilities.invokeLater(() -> {
                labelEtat.setText("État: Connecté");
                labelEtat.setForeground(Color.GREEN);
                btnConnecter.setEnabled(false);
                btnDeconnecter.setEnabled(true);
                btnEnvoyer.setEnabled(true);
                champMessage.setEnabled(true);
                champServeur.setEnabled(false);
                champPort.setEnabled(false);
                champMessage.requestFocus();
                zoneMessages.append("=== Connecté au serveur ===\n");
            });
            
            // Thread de réception
            threadReception = new Thread(() -> {
                String message;
                try {
                    while (connecte && (message = in.readLine()) != null) {
                        final String msg = message;
                        SwingUtilities.invokeLater(() -> {
                            zoneMessages.append("Serveur: " + msg + "\n");
                        });
                    }
                } catch (SocketException e) {
                    // Fermeture normale
                } catch (IOException e) {
                    if (connecte) {
                        SwingUtilities.invokeLater(() -> {
                            zoneMessages.append("Erreur de connexion!\n");
                        });
                    }
                } finally {
                    if (connecte) {
                        SwingUtilities.invokeLater(() -> deconnecterServeur());
                    }
                }
            });
            
            threadReception.start();
            
        } catch (NumberFormatException e) {
            zoneMessages.append("Port invalide!\n");
        } catch (IOException e) {
            zoneMessages.append("Impossible de se connecter: " + e.getMessage() + "\n");
        }
    }

    private void deconnecterServeur() {
        if (!connecte) return;
        
        connecte = false;
        
        try {
            if (out != null) out.close();
            if (in != null) in.close();
            if (socket != null) socket.close();
        } catch (IOException e) {
            // Ignorer
        }
        
        if (threadReception != null) {
            threadReception.interrupt();
        }
        
        labelEtat.setText("État: Déconnecté");
        labelEtat.setForeground(Color.RED);
        btnConnecter.setEnabled(true);
        btnDeconnecter.setEnabled(false);
        btnEnvoyer.setEnabled(false);
        champMessage.setEnabled(false);
        champServeur.setEnabled(true);
        champPort.setEnabled(true);
        
        zoneMessages.append("=== Déconnecté ===\n");
    }

    private void envoyerMessage() {
        String message = champMessage.getText().trim();
        if (!message.isEmpty() && out != null) {
            zoneMessages.append("Client: " + message + "\n");
            out.println(message);
            champMessage.setText("");
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ClientGUI());
    }
}