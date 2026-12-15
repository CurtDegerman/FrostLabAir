
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Iterator;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriter;
import javax.imageio.IIOImage;
import javax.imageio.ImageTypeSpecifier;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageOutputStream;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;

public class FrostLabAir extends JFrame {

    private final CanvasPanel canvas = new CanvasPanel();
    private final ArrayList<Item> items = new ArrayList<>();
    private final ArrayList<Snow> snow = new ArrayList<>();

    private Timer timer;
    private Item selected;

    private int snowSize = 20;
    private int snowCount = 100;
    private int snowSpeed = 5;
    private String wind = "Слабый ветер";

    private boolean running = false;
    private JPanel controls;

    // Элемент открытки: картинка или надпись
    private class Item {
        BufferedImage image;
        String text;
        int x, y, w, h;
        Color color = Color.WHITE;
        int fontSize = 36;

        Item(BufferedImage image, int x, int y) {
            this.image = image;
            this.x = x;
            this.y = y;
            w = image.getWidth();
            h = image.getHeight();

            double scale = Math.min(1.0,
                    Math.min(250.0 / w, 250.0 / h));

            w = Math.max(1, (int) (w * scale));
            h = Math.max(1, (int) (h * scale));
        }

        Item(String text, int x, int y) {
            this.text = text;
            this.x = x;
            this.y = y;
            this.w = 250;
            this.h = 55;
        }
    }

    // Снежинка
    private class Snow {
        double x, y, speed, drift, phase;

        Snow() {
            reset(true);
        }

        void reset(boolean anywhere) {
            x = Math.random() * Math.max(1, canvas.getWidth());

            y = anywhere
                    ? Math.random() * Math.max(1, canvas.getHeight())
                    : -Math.random() * 300;

            speed = 0.7 + Math.random() * 1.5;
            drift = Math.random() * 2 - 1;
            phase = Math.random() * 6.28;
        }

        void update() {
            y += speed * snowSpeed / 5.0;

            switch (wind) {
                case "Слабый ветер":
                    x += drift * 0.3;
                    break;

                case "Средний ветер":
                    x += Math.sin(phase) * 1.5;
                    break;

                case "Сильный ветер":
                    x += Math.sin(phase) * 3.5;
                    break;

                case "Метель":
                    x += Math.sin(phase) * 6 + drift * 3;
                    break;
            }

            phase += 0.025;

            if (y > canvas.getHeight()) {
                reset(false);
            }

            if (x > canvas.getWidth()) {
                x = 0;
            }

            if (x < 0) {
                x = canvas.getWidth();
            }
        }
    }

    public FrostLabAir() {
        setTitle("FrostLab Air — Редактор открыток");
        setSize(1100, 750);
        setMinimumSize(new Dimension(800, 550));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        controls = createControls();

        add(controls, BorderLayout.WEST);
        add(canvas, BorderLayout.CENTER);

        for (int i = 0; i < snowCount; i++) {
            snow.add(new Snow());
        }

        timer = new Timer(30, e -> {
            if (running) {
                for (Snow s : snow) {
                    s.update();
                }

                canvas.repaint();
            }
        });

        timer.start();

        // Esc возвращает панель управления
        getRootPane().getInputMap(
                JComponent.WHEN_IN_FOCUSED_WINDOW
        ).put(KeyStroke.getKeyStroke("ESCAPE"), "exitFull");

        getRootPane().getActionMap().put("exitFull",
                new AbstractAction() {
            public void actionPerformed(ActionEvent e) {
                controls.setVisible(true);
                setExtendedState(JFrame.NORMAL);
                setUndecorated(false);
                revalidate();
            }
        });
    }

    private JPanel createControls() {
        JPanel panel = new JPanel();
        panel.setPreferredSize(new Dimension(250, 0));
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 12, 15, 12));
        panel.setBackground(new Color(235, 243, 250));

        JLabel title = new JLabel("FROSTLAB AIR");
        title.setFont(new Font("Arial", Font.BOLD, 21));
        panel.add(title);

        panel.add(Box.createVerticalStrut(20));

        addButton(panel, "Добавить фоновую картинку",
                () -> addImage());

        addButton(panel, "Добавить надпись",
                () -> addText());

        addButton(panel, "Удалить выбранный элемент",
                () -> deleteSelected());

        addButton(panel, "Настройки снега",
                () -> snowSettings());

        addButton(panel, "▶ Запустить / Остановить снег",
                () -> {
                    running = !running;
                    canvas.repaint();
                });

        addButton(panel, "Применить настройки",
                () -> canvas.repaint());

        addButton(panel, "Сохранить открытку PNG",
                () -> saveImage());

        // НОВАЯ КНОПКА СОХРАНЕНИЯ GIF
        addButton(panel, "Сохранить открытку GIF",
                () -> saveGIF());

        addButton(panel, "Полноэкранный режим",
                () -> fullScreen());

        return panel;
    }

    private void addButton(JPanel panel, String name, Runnable action) {
        JButton button = new JButton(name);
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(230, 42));
        button.addActionListener(e -> action.run());
        panel.add(button);
        panel.add(Box.createVerticalStrut(9));
    }

    // Добавление изображения
    private void addImage() {
        JFileChooser chooser = new JFileChooser();

        chooser.setFileFilter(new FileNameExtensionFilter(
                "Изображения PNG, JPG", "png", "jpg", "jpeg"));

        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                BufferedImage img = ImageIO.read(chooser.getSelectedFile());

                if (img == null) {
                    throw new Exception("Формат не поддерживается");
                }

                Item item = new Item(img, 100, 100);
                items.add(item);
                selected = item;
                canvas.repaint();

            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage());
            }
        }
    }

    // Добавление текста
    private void addText() {
        JTextField field = new JTextField("С Новым годом!");

        JSpinner size = new JSpinner(
                new SpinnerNumberModel(36, 10, 150, 2));

        JButton colorButton = new JButton("Выбрать цвет");
        final Color[] color = {Color.WHITE};

        colorButton.addActionListener(e -> {
            Color c = JColorChooser.showDialog(
                    this, "Цвет надписи", color[0]);

            if (c != null) {
                color[0] = c;
            }
        });

        JPanel form = new JPanel(new GridLayout(0, 1, 5, 5));
        form.add(new JLabel("Текст:"));
        form.add(field);
        form.add(new JLabel("Размер шрифта:"));
        form.add(size);
        form.add(colorButton);

        if (JOptionPane.showConfirmDialog(
                this, form, "Новая надпись",
                JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {

            Item item = new Item(field.getText(), 100, 100);
            item.fontSize = (int) size.getValue();
            item.color = color[0];

            items.add(item);
            selected = item;
            canvas.repaint();
        }
    }

    // Удаление элемента
    private void deleteSelected() {
        if (selected != null) {
            items.remove(selected);
            selected = null;
            canvas.repaint();
        }
    }

    // Настройки снега
    private void snowSettings() {
        JSlider size = new JSlider(3, 60, snowSize);
        JSlider count = new JSlider(10, 500, snowCount);
        JSlider speed = new JSlider(1, 10, snowSpeed);

        JComboBox<String> windBox = new JComboBox<>(
                new String[]{
                    "Слабый ветер",
                    "Средний ветер",
                    "Сильный ветер",
                    "Метель"
                });

        windBox.setSelectedItem(wind);

        JPanel form = new JPanel(new GridLayout(0, 1, 5, 5));

        form.add(new JLabel("Размер снежинок:"));
        form.add(size);

        form.add(new JLabel("Количество снежинок:"));
        form.add(count);

        form.add(new JLabel("Скорость падения:"));
        form.add(speed);

        form.add(new JLabel("Стиль движения:"));
        form.add(windBox);

        if (JOptionPane.showConfirmDialog(
                this, form, "Настройки анимации",
                JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {

            snowSize = size.getValue();
            snowCount = count.getValue();
            snowSpeed = speed.getValue();
            wind = (String) windBox.getSelectedItem();

            while (snow.size() < snowCount) {
                snow.add(new Snow());
            }

            while (snow.size() > snowCount) {
                snow.remove(snow.size() - 1);
            }

            canvas.repaint();
        }
    }

    // Полноэкранный режим
    private void fullScreen() {
        controls.setVisible(false);
        dispose();
        setUndecorated(true);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setVisible(true);
    }

    // Сохранение обычной открытки PNG
    private void saveImage() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("FrostLab.png"));

        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                BufferedImage image = new BufferedImage(
                        canvas.getWidth(),
                        canvas.getHeight(),
                        BufferedImage.TYPE_INT_ARGB);

                Graphics2D g = image.createGraphics();
                canvas.paint(g);
                g.dispose();

                File file = chooser.getSelectedFile();

                if (!file.getName().toLowerCase().endsWith(".png")) {
                    file = new File(file.getAbsolutePath() + ".png");
                }

                ImageIO.write(image, "png", file);

                JOptionPane.showMessageDialog(
                        this, "Открытка PNG сохранена!");

            } catch (Exception ex) {
                JOptionPane.showMessageDialog(
                        this, "Ошибка: " + ex.getMessage());
            }
        }
    }

    // НОВОЕ: СОХРАНЕНИЕ АНИМИРОВАННОЙ ОТКРЫТКИ GIF
    private void saveGIF() {

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Сохранить анимированную открытку");
        chooser.setSelectedFile(new File("FrostLab.gif"));

        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File file = chooser.getSelectedFile();

        if (!file.getName().toLowerCase().endsWith(".gif")) {
            file = new File(file.getAbsolutePath() + ".gif");
        }

        ImageWriter writer = null;
        ImageOutputStream out = null;

        // Сохраняем исходное состояние анимации
        boolean oldRunning = running;

        double[] oldX = new double[snow.size()];
        double[] oldY = new double[snow.size()];
        double[] oldPhase = new double[snow.size()];

        for (int i = 0; i < snow.size(); i++) {
            oldX[i] = snow.get(i).x;
            oldY[i] = snow.get(i).y;
            oldPhase[i] = snow.get(i).phase;
        }

        try {
            int width = canvas.getWidth();
            int height = canvas.getHeight();

            if (width <= 0 || height <= 0) {
                throw new Exception("Размер холста должен быть больше нуля.");
            }

            Iterator<ImageWriter> writers =
                    ImageIO.getImageWritersBySuffix("gif");

            if (!writers.hasNext()) {
                throw new Exception("GIF-кодировщик не найден.");
            }

            writer = writers.next();

            out = ImageIO.createImageOutputStream(file);

            if (out == null) {
                throw new Exception("Не удалось создать файл GIF.");
            }

            writer.setOutput(out);
            writer.prepareWriteSequence(null);

            // Для GIF снег должен быть виден
            running = true;

            // Создаём 40 кадров
            for (int f = 0; f < 40; f++) {

                // Обновляем движение снежинок
                for (Snow s : snow) {
                    s.update();
                }

                BufferedImage frame = new BufferedImage(
                        width,
                        height,
                        BufferedImage.TYPE_INT_RGB);

                Graphics2D g = frame.createGraphics();

                canvas.paint(g);

                g.dispose();

                ImageTypeSpecifier type =
                        ImageTypeSpecifier.createFromRenderedImage(frame);

                IIOMetadata meta = writer.getDefaultImageMetadata(
                        type,
                        writer.getDefaultWriteParam());

                String format = meta.getNativeMetadataFormatName();

                IIOMetadataNode root =
                        (IIOMetadataNode) meta.getAsTree(format);

                // Управление временем показа кадра
                IIOMetadataNode control =
                        (IIOMetadataNode) root.getElementsByTagName(
                                "GraphicControlExtension").item(0);

                control.setAttribute("disposalMethod", "none");
                control.setAttribute("userInputFlag", "FALSE");
                control.setAttribute("transparentColorFlag", "FALSE");
                control.setAttribute("delayTime", "8");

                // Зацикливание GIF
                if (f == 0) {
                    IIOMetadataNode extensions =
                            new IIOMetadataNode("ApplicationExtensions");

                    IIOMetadataNode app =
                            new IIOMetadataNode("ApplicationExtension");

                    app.setAttribute("applicationID", "NETSCAPE");
                    app.setAttribute("authenticationCode", "2.0");

                    app.setUserObject(new byte[]{
                        1, 0, 0
                    });

                    extensions.appendChild(app);
                    root.appendChild(extensions);
                }

                meta.setFromTree(format, root);

                writer.writeToSequence(
                        new IIOImage(frame, null, meta),
                        writer.getDefaultWriteParam());

                frame.flush();
            }

            writer.endWriteSequence();

            JOptionPane.showMessageDialog(
                    this,
                    "Анимированная открытка GIF сохранена!\n\n"
                    + file.getAbsolutePath(),
                    "Сохранение GIF",
                    JOptionPane.INFORMATION_MESSAGE);

        } catch (Exception ex) {

            JOptionPane.showMessageDialog(
                    this,
                    "Ошибка сохранения GIF:\n" + ex.getMessage(),
                    "Ошибка",
                    JOptionPane.ERROR_MESSAGE);

        } finally {

            // Восстанавливаем прежнее положение снежинок
            for (int i = 0; i < snow.size(); i++) {
                snow.get(i).x = oldX[i];
                snow.get(i).y = oldY[i];
                snow.get(i).phase = oldPhase[i];
            }

            running = oldRunning;

            if (writer != null) {
                writer.dispose();
            }

            if (out != null) {
                try {
                    out.close();
                } catch (Exception ex) {
                    System.out.println(
                            "Ошибка закрытия GIF: " + ex.getMessage());
                }
            }

            canvas.repaint();
        }
    }

    // Холст открытки
    private class CanvasPanel extends JPanel {

        int dragX, dragY;
        boolean resizing = false;

        CanvasPanel() {
            setBackground(new Color(20, 35, 55));

            MouseAdapter mouse = new MouseAdapter() {

                public void mousePressed(MouseEvent e) {
                    selected = null;

                    for (int i = items.size() - 1; i >= 0; i--) {
                        Item item = items.get(i);

                        if (e.getX() >= item.x
                                && e.getX() <= item.x + item.w
                                && e.getY() >= item.y
                                && e.getY() <= item.y + item.h) {

                            selected = item;

                            dragX = e.getX() - item.x;
                            dragY = e.getY() - item.y;

                            resizing = e.getX() > item.x + item.w - 18
                                    && e.getY() > item.y + item.h - 18;

                            break;
                        }
                    }

                    repaint();
                }

                public void mouseDragged(MouseEvent e) {
                    if (selected == null) {
                        return;
                    }

                    if (resizing) {
                        selected.w = Math.max(20, e.getX() - selected.x);
                        selected.h = Math.max(20, e.getY() - selected.y);
                    } else {
                        selected.x = e.getX() - dragX;
                        selected.y = e.getY() - dragY;
                    }

                    repaint();
                }

                public void mouseReleased(MouseEvent e) {
                    resizing = false;
                }

                public void mouseMoved(MouseEvent e) {
                    setCursor(Cursor.getPredefinedCursor(
                            Cursor.HAND_CURSOR));
                }
            };

            addMouseListener(mouse);
            addMouseMotionListener(mouse);
        }

        protected void paintComponent(Graphics g) {
            super.paintComponent(g);

            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            // Рисование картинок и надписей
            for (Item item : items) {

                if (item.image != null) {
                    g2.drawImage(
                            item.image,
                            item.x,
                            item.y,
                            item.w,
                            item.h,
                            null);
                } else {
                    g2.setFont(new Font(
                            "Arial",
                            Font.BOLD,
                            item.fontSize));

                    g2.setColor(item.color);

                    g2.drawString(
                            item.text,
                            item.x,
                            item.y + item.fontSize);
                }

                // Рамка выбранного элемента
                if (item == selected) {
                    g2.setColor(Color.CYAN);

                    g2.drawRect(
                            item.x,
                            item.y,
                            item.w,
                            item.h);

                    g2.fillRect(
                            item.x + item.w - 12,
                            item.y + item.h - 12,
                            12,
                            12);
                }
            }

            // Снег поверх открытки
            if (running) {
                g2.setColor(Color.WHITE);

                for (Snow s : snow) {
                    int sz = snowSize;

                    g2.fillOval(
                            (int) s.x,
                            (int) s.y,
                            sz,
                            sz);
                }
            }

            g2.dispose();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() ->
                new FrostLabAir().setVisible(true));
    }
}
