package com.sunnyslopes.dungeonfinder.app;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Main window: single-seed tab + simplified batch tab (multimonument-style).
 */
public final class DungeonFinderFrame extends JFrame {
    private static final String[] VERSIONS = {
        "1.18", "1.18.1", "1.18.2", "1.19", "1.19.1", "1.19.2", "1.19.3", "1.19.4",
        "1.20", "1.20.1", "1.20.2", "1.20.3", "1.20.4", "1.20.5", "1.20.6",
        "1.21", "1.21.1", "1.21.2", "1.21.3", "1.21.4", "1.21.5", "1.21.6", "1.21.7",
        "1.21.8", "1.21.9", "1.21.10", "1.21.11", "26.1", "26.1.1", "26.1.2", "26.2", "26.3",
        "26.4"
    };

    private final ResultTableModel tableModel = new ResultTableModel();
    private final JTable resultTable = new JTable(tableModel);
    private final SearchRunner runner = new SearchRunner();

    private JTabbedPane tabs;
    private JComboBox<String> languageCombo;
    private JTextField seedField;
    private JComboBox<String> versionCombo;
    private JSpinner threadsSpinner;
    private JSpinner minXSpinner, maxXSpinner, minZSpinner, maxZSpinner;
    private JSpinner squareSpinner;
    private JRadioButton modeSingle, modeMulti;
    private JSpinner linksSpinner;
    private JSpinner tileSpinner;
    private JCheckBox mobSkel, mobZombie, mobSpider, mobCaveSpider;
    private JCheckBox layerNormal, layerDeep;
    private JCheckBox sourceDungeon, sourceMineshaft;
    private JLabel statusLabel;
    private JButton startBtn, stopBtn, exportBtn, copyTpBtn;
    private JTextField batchFileField;
    private File batchSeedFile;

    // Batch mirrors of key controls
    private JComboBox<String> batchVersionCombo;
    private JSpinner batchThreadsSpinner;
    private JSpinner batchMinX, batchMaxX, batchMinZ, batchMaxZ;
    private JSpinner batchSquareSpinner;
    private JRadioButton batchModeSingle, batchModeMulti;
    private JSpinner batchLinksSpinner;
    private JSpinner batchTileSpinner;
    private JCheckBox batchMobSkel, batchMobZombie, batchMobSpider, batchMobCaveSpider;
    private JCheckBox batchLayerNormal, batchLayerDeep;
    private JCheckBox batchSourceDungeon, batchSourceMineshaft;

    public DungeonFinderFrame() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setPreferredSize(new Dimension(1100, 700));
        buildUi();
        applyI18n();
        pack();
        setLocationRelativeTo(null);
    }

    private void buildUi() {
        tabs = new JTabbedPane();
        tabs.addTab("single", buildSingleTab());
        tabs.addTab("batch", buildBatchTab());
        tabs.addChangeListener(e -> updateModeEnable());
        updateModeEnable();

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        languageCombo = new JComboBox<>(new String[] {"zh_CN", "en_US"});
        languageCombo.setSelectedItem(
                I18n.getCurrentLocale().getLanguage().equals("zh") ? "zh_CN" : "en_US");
        languageCombo.addActionListener(e -> {
            String v = (String) languageCombo.getSelectedItem();
            if ("zh_CN".equals(v)) {
                I18n.setLocale(java.util.Locale.SIMPLIFIED_CHINESE);
            } else {
                I18n.setLocale(java.util.Locale.US);
            }
            applyI18n();
        });
        top.add(new JLabel("Lang"));
        top.add(languageCombo);

        resultTable.setAutoCreateRowSorter(true);
        JScrollPane scroll = new JScrollPane(resultTable);
        scroll.setPreferredSize(new Dimension(640, 480));

        JPanel right = new JPanel(new BorderLayout(4, 4));
        right.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        statusLabel = new JLabel(" ");
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        startBtn = new JButton();
        stopBtn = new JButton();
        exportBtn = new JButton();
        copyTpBtn = new JButton();
        stopBtn.setEnabled(false);
        startBtn.addActionListener(e -> startSearch());
        stopBtn.addActionListener(e -> runner.stop());
        exportBtn.addActionListener(e -> exportResults());
        copyTpBtn.addActionListener(e -> copySelectedTp());
        actions.add(startBtn);
        actions.add(stopBtn);
        actions.add(exportBtn);
        actions.add(copyTpBtn);
        right.add(actions, BorderLayout.NORTH);
        right.add(scroll, BorderLayout.CENTER);
        right.add(statusLabel, BorderLayout.SOUTH);

        JPanel root = new JPanel(new BorderLayout());
        root.add(top, BorderLayout.NORTH);
        root.add(tabs, BorderLayout.WEST);
        root.add(right, BorderLayout.CENTER);
        setContentPane(root);
    }

    private JPanel buildSingleTab() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 3, 3, 3);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridx = 0;
        c.gridy = 0;

        seedField = new JTextField(14);
        versionCombo = new JComboBox<>(VERSIONS);
        versionCombo.setSelectedItem("26.4");
        threadsSpinner = new JSpinner(new SpinnerNumberModel(
                Runtime.getRuntime().availableProcessors(), 1, 256, 1));
        minXSpinner = new JSpinner(new SpinnerNumberModel(-512, -30_000_000, 30_000_000, 16));
        maxXSpinner = new JSpinner(new SpinnerNumberModel(512, -30_000_000, 30_000_000, 16));
        minZSpinner = new JSpinner(new SpinnerNumberModel(-512, -30_000_000, 30_000_000, 16));
        maxZSpinner = new JSpinner(new SpinnerNumberModel(512, -30_000_000, 30_000_000, 16));
        squareSpinner = new JSpinner(new SpinnerNumberModel(1024, 16, 60_000_000, 16));
        modeSingle = new JRadioButton();
        modeMulti = new JRadioButton();
        ButtonGroup modeGroup = new ButtonGroup();
        modeGroup.add(modeSingle);
        modeGroup.add(modeMulti);
        modeSingle.setSelected(true);
        linksSpinner = new JSpinner(new SpinnerNumberModel(2, 2, 16, 1));
        tileSpinner = new JSpinner(new SpinnerNumberModel(2048, 0, 100_000, 256));
        mobSkel = new JCheckBox("skeleton", true);
        mobZombie = new JCheckBox("zombie", true);
        mobSpider = new JCheckBox("spider", true);
        mobCaveSpider = new JCheckBox("cave_spider", true);
        layerNormal = new JCheckBox("normal", true);
        layerDeep = new JCheckBox("deep", true);
        sourceDungeon = new JCheckBox("dungeon", true);
        sourceMineshaft = new JCheckBox("mineshaft", true);

        int y = 0;
        y = addRow(p, c, y, "seed", seedField);
        y = addRow(p, c, y, "version", versionCombo);
        y = addRow(p, c, y, "threads", threadsSpinner);
        y = addRow(p, c, y, "minX", minXSpinner);
        y = addRow(p, c, y, "maxX", maxXSpinner);
        y = addRow(p, c, y, "minZ", minZSpinner);
        y = addRow(p, c, y, "maxZ", maxZSpinner);

        JButton applySquare = new JButton();
        applySquare.setName("applySquare");
        applySquare.addActionListener(e -> {
            int side = (Integer) squareSpinner.getValue();
            int half = side / 2;
            minXSpinner.setValue(-half);
            maxXSpinner.setValue(half);
            minZSpinner.setValue(-half);
            maxZSpinner.setValue(half);
        });
        y = addRow(p, c, y, "square", squareSpinner);
        c.gridx = 1;
        c.gridy = y++;
        p.add(applySquare, c);

        JPanel modePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        modePanel.add(modeSingle);
        modePanel.add(modeMulti);
        y = addRow(p, c, y, "mode", modePanel);
        y = addRow(p, c, y, "links", linksSpinner);
        y = addRow(p, c, y, "tile", tileSpinner);

        JPanel mobPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        mobPanel.add(mobSkel);
        mobPanel.add(mobZombie);
        mobPanel.add(mobSpider);
        mobPanel.add(mobCaveSpider);
        y = addRow(p, c, y, "mob", mobPanel);

        JPanel layerPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        layerPanel.add(layerNormal);
        layerPanel.add(layerDeep);
        y = addRow(p, c, y, "layer", layerPanel);

        JPanel sourcePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        sourcePanel.add(sourceDungeon);
        sourcePanel.add(sourceMineshaft);
        y = addRow(p, c, y, "source", sourcePanel);

        modeSingle.addActionListener(e -> updateModeEnable());
        modeMulti.addActionListener(e -> updateModeEnable());

        // stash applySquare for i18n
        applySquare.putClientProperty("i18n", "btn.applySquare");
        return p;
    }

    private JPanel buildBatchTab() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 3, 3, 3);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;

        batchFileField = new JTextField(18);
        batchFileField.setEditable(false);
        JButton pick = new JButton();
        pick.putClientProperty("i18n", "btn.pickSeeds");
        pick.addActionListener(e -> {
            JFileChooser fc = new JFileChooser();
            fc.setFileFilter(new FileNameExtensionFilter("Text", "txt", "csv", "seeds"));
            if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                batchSeedFile = fc.getSelectedFile();
                batchFileField.setText(batchSeedFile.getAbsolutePath());
            }
        });

        batchVersionCombo = new JComboBox<>(VERSIONS);
        batchVersionCombo.setSelectedItem("26.4");
        batchThreadsSpinner = new JSpinner(new SpinnerNumberModel(
                Runtime.getRuntime().availableProcessors(), 1, 256, 1));
        batchMinX = new JSpinner(new SpinnerNumberModel(-512, -30_000_000, 30_000_000, 16));
        batchMaxX = new JSpinner(new SpinnerNumberModel(512, -30_000_000, 30_000_000, 16));
        batchMinZ = new JSpinner(new SpinnerNumberModel(-512, -30_000_000, 30_000_000, 16));
        batchMaxZ = new JSpinner(new SpinnerNumberModel(512, -30_000_000, 30_000_000, 16));
        batchSquareSpinner = new JSpinner(new SpinnerNumberModel(1024, 16, 60_000_000, 16));
        batchModeSingle = new JRadioButton();
        batchModeMulti = new JRadioButton();
        ButtonGroup g = new ButtonGroup();
        g.add(batchModeSingle);
        g.add(batchModeMulti);
        batchModeSingle.setSelected(true);
        batchLinksSpinner = new JSpinner(new SpinnerNumberModel(2, 2, 16, 1));
        batchTileSpinner = new JSpinner(new SpinnerNumberModel(2048, 0, 100_000, 256));
        batchMobSkel = new JCheckBox("skeleton", true);
        batchMobZombie = new JCheckBox("zombie", true);
        batchMobSpider = new JCheckBox("spider", true);
        batchMobCaveSpider = new JCheckBox("cave_spider", true);
        batchLayerNormal = new JCheckBox("normal", true);
        batchLayerDeep = new JCheckBox("deep", true);
        batchSourceDungeon = new JCheckBox("dungeon", true);
        batchSourceMineshaft = new JCheckBox("mineshaft", true);

        int y = 0;
        JPanel fileRow = new JPanel(new BorderLayout(4, 0));
        fileRow.add(batchFileField, BorderLayout.CENTER);
        fileRow.add(pick, BorderLayout.EAST);
        y = addRow(p, c, y, "seedFile", fileRow);
        y = addRow(p, c, y, "version", batchVersionCombo);
        y = addRow(p, c, y, "threads", batchThreadsSpinner);
        y = addRow(p, c, y, "minX", batchMinX);
        y = addRow(p, c, y, "maxX", batchMaxX);
        y = addRow(p, c, y, "minZ", batchMinZ);
        y = addRow(p, c, y, "maxZ", batchMaxZ);

        JButton batchApplySquare = new JButton();
        batchApplySquare.putClientProperty("i18n", "btn.applySquare");
        batchApplySquare.addActionListener(e -> {
            int side = (Integer) batchSquareSpinner.getValue();
            int half = side / 2;
            batchMinX.setValue(-half);
            batchMaxX.setValue(half);
            batchMinZ.setValue(-half);
            batchMaxZ.setValue(half);
        });
        y = addRow(p, c, y, "square", batchSquareSpinner);
        c.gridx = 1;
        c.gridy = y++;
        p.add(batchApplySquare, c);

        JPanel modePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        modePanel.add(batchModeSingle);
        modePanel.add(batchModeMulti);
        y = addRow(p, c, y, "mode", modePanel);
        y = addRow(p, c, y, "links", batchLinksSpinner);
        y = addRow(p, c, y, "tile", batchTileSpinner);
        JPanel mobPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        mobPanel.add(batchMobSkel);
        mobPanel.add(batchMobZombie);
        mobPanel.add(batchMobSpider);
        mobPanel.add(batchMobCaveSpider);
        y = addRow(p, c, y, "mob", mobPanel);
        JPanel layerPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        layerPanel.add(batchLayerNormal);
        layerPanel.add(batchLayerDeep);
        y = addRow(p, c, y, "layer", layerPanel);
        JPanel sourcePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        sourcePanel.add(batchSourceDungeon);
        sourcePanel.add(batchSourceMineshaft);
        y = addRow(p, c, y, "source", sourcePanel);

        batchModeSingle.addActionListener(e -> updateModeEnable());
        batchModeMulti.addActionListener(e -> updateModeEnable());
        return p;
    }

    private int addRow(JPanel p, GridBagConstraints c, int y, String key, java.awt.Component field) {
        JLabel lab = new JLabel();
        lab.putClientProperty("i18nKey", key);
        c.gridx = 0;
        c.gridy = y;
        c.weightx = 0;
        p.add(lab, c);
        c.gridx = 1;
        c.weightx = 1;
        p.add(field, c);
        return y + 1;
    }

    private void updateModeEnable() {
        boolean multi = modeMulti != null && modeMulti.isSelected();
        if (linksSpinner != null) {
            linksSpinner.setEnabled(multi);
        }
        if (layerNormal != null) {
            layerNormal.setEnabled(!multi);
        }
        if (layerDeep != null) {
            layerDeep.setEnabled(!multi);
        }
        boolean bMulti = batchModeMulti != null && batchModeMulti.isSelected();
        if (batchLinksSpinner != null) {
            batchLinksSpinner.setEnabled(bMulti);
        }
        if (batchLayerNormal != null) {
            batchLayerNormal.setEnabled(!bMulti);
        }
        if (batchLayerDeep != null) {
            batchLayerDeep.setEnabled(!bMulti);
        }
        if (tabs != null) {
            tableModel.setMultiMode(tabs.getSelectedIndex() == 0 ? multi : bMulti);
        }
    }

    private void applyI18n() {
        setTitle(I18n.get("app.title"));
        tabs.setTitleAt(0, I18n.get("tab.single"));
        tabs.setTitleAt(1, I18n.get("tab.batch"));
        startBtn.setText(I18n.get("btn.start"));
        stopBtn.setText(I18n.get("btn.stop"));
        exportBtn.setText(I18n.get("btn.export"));
        copyTpBtn.setText(I18n.get("btn.copyTp"));
        modeSingle.setText(I18n.get("mode.single"));
        modeMulti.setText(I18n.get("mode.multi"));
        batchModeSingle.setText(I18n.get("mode.single"));
        batchModeMulti.setText(I18n.get("mode.multi"));
        relabel(getContentPane());
        tableModel.fireTableStructureChanged();
    }

    private void relabel(java.awt.Component comp) {
        if (comp instanceof JLabel lab) {
            Object key = lab.getClientProperty("i18nKey");
            if (key instanceof String s) {
                lab.setText(I18n.get("label." + s));
            }
        }
        if (comp instanceof JButton btn) {
            Object key = btn.getClientProperty("i18n");
            if (key instanceof String s) {
                btn.setText(I18n.get(s));
            }
        }
        if (comp instanceof java.awt.Container cont) {
            for (java.awt.Component child : cont.getComponents()) {
                relabel(child);
            }
        }
    }

    private SearchParams collectParams() {
        SearchParams p = new SearchParams();
        boolean batch = tabs.getSelectedIndex() == 1;
        if (batch) {
            p.version = (String) batchVersionCombo.getSelectedItem();
            p.threads = (Integer) batchThreadsSpinner.getValue();
            p.minX = (Integer) batchMinX.getValue();
            p.maxX = (Integer) batchMaxX.getValue();
            p.minZ = (Integer) batchMinZ.getValue();
            p.maxZ = (Integer) batchMaxZ.getValue();
            p.multi = batchModeMulti.isSelected();
            p.links = (Integer) batchLinksSpinner.getValue();
            p.tileSize = (Integer) batchTileSpinner.getValue();
            p.allowSkeleton = batchMobSkel.isSelected();
            p.allowZombie = batchMobZombie.isSelected();
            p.allowSpider = batchMobSpider.isSelected();
            p.allowCaveSpider = batchMobCaveSpider.isSelected();
            p.allowNormal = batchLayerNormal.isSelected();
            p.allowDeep = batchLayerDeep.isSelected();
            p.sourceDungeon = batchSourceDungeon.isSelected();
            p.sourceMineshaft = batchSourceMineshaft.isSelected();
            p.seeds.addAll(readSeedFile(batchSeedFile));
        } else {
            p.version = (String) versionCombo.getSelectedItem();
            p.threads = (Integer) threadsSpinner.getValue();
            p.minX = (Integer) minXSpinner.getValue();
            p.maxX = (Integer) maxXSpinner.getValue();
            p.minZ = (Integer) minZSpinner.getValue();
            p.maxZ = (Integer) maxZSpinner.getValue();
            p.multi = modeMulti.isSelected();
            p.links = (Integer) linksSpinner.getValue();
            p.tileSize = (Integer) tileSpinner.getValue();
            p.allowSkeleton = mobSkel.isSelected();
            p.allowZombie = mobZombie.isSelected();
            p.allowSpider = mobSpider.isSelected();
            p.allowCaveSpider = mobCaveSpider.isSelected();
            p.allowNormal = layerNormal.isSelected();
            p.allowDeep = layerDeep.isSelected();
            p.sourceDungeon = sourceDungeon.isSelected();
            p.sourceMineshaft = sourceMineshaft.isSelected();
            try {
                p.seeds.add(Long.parseLong(seedField.getText().trim()));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException(I18n.get("error.badSeed"));
            }
        }
        if (p.seeds.isEmpty()) {
            throw new IllegalArgumentException(I18n.get("error.noSeeds"));
        }
        return p;
    }

    private List<Long> readSeedFile(File file) {
        List<Long> seeds = new ArrayList<>();
        if (file == null || !file.isFile()) {
            return seeds;
        }
        try (BufferedReader br = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                int comma = line.indexOf(',');
                if (comma > 0) {
                    line = line.substring(0, comma).trim();
                }
                seeds.add(Long.parseLong(line));
            }
        } catch (Exception e) {
            throw new IllegalArgumentException(I18n.get("error.seedFile", e.getMessage()));
        }
        return seeds;
    }

    private void startSearch() {
        if (runner.isRunning()) {
            return;
        }
        final SearchParams params;
        try {
            params = collectParams();
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), I18n.get("error.title"),
                    JOptionPane.ERROR_MESSAGE);
            return;
        }
        tableModel.setMultiMode(params.multi);
        tableModel.clear();
        setSearchControlsRunning(true);
        runner.start(params, new SearchRunner.Listener() {
            @Override
            public void onStarted() {
                statusLabel.setText(I18n.get("status.started"));
            }

            @Override
            public void onProgress(String message) {
                statusLabel.setText(message);
            }

            @Override
            public void onSeedDone(long seed, List<ResultRow> rows) {
                tableModel.addAll(rows);
            }

            @Override
            public void onFinished(boolean cancelled) {
                setSearchControlsRunning(false);
                try {
                    statusLabel.setText(cancelled ? I18n.get("status.cancelled")
                            : I18n.get("status.done", Integer.toString(tableModel.getRowCount())));
                } catch (Throwable ignored) {
                    statusLabel.setText(cancelled ? I18n.get("status.cancelled") : I18n.get("status.done", "?"));
                }
            }

            @Override
            public void onError(String message) {
                setSearchControlsRunning(false);
                statusLabel.setText(message);
                JOptionPane.showMessageDialog(DungeonFinderFrame.this, message, I18n.get("error.title"),
                        JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private void setSearchControlsRunning(boolean running) {
        // Always touch both buttons; keep Start usable after any terminal state.
        startBtn.setEnabled(!running);
        stopBtn.setEnabled(running);
        startBtn.repaint();
        stopBtn.repaint();
    }

    private void exportResults() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File(tableModel.isMultiMode() ? "clusters.csv" : "dungeons.csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File out = fc.getSelectedFile();
        try (BufferedWriter w = Files.newBufferedWriter(out.toPath(), StandardCharsets.UTF_8)) {
            if (tableModel.isMultiMode()) {
                w.write("seed,links,afk_x,afk_y,afk_z,origin_distance,spawners\n");
                for (ResultRow r : tableModel.getRows()) {
                    w.write(r.seed + "," + r.links + "," + r.x + "," + r.y + "," + r.z + ","
                            + r.originDistance + ",\"" + r.spawnersSummary + "\"\n");
                }
            } else {
                w.write("seed,x,y,z,mob,layer,source\n");
                for (ResultRow r : tableModel.getRows()) {
                    w.write(r.seed + "," + r.x + "," + r.y + "," + r.z + "," + r.mob + "," + r.layer
                            + "," + r.source + "\n");
                }
            }
            statusLabel.setText(I18n.get("status.exported", out.getAbsolutePath()));
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), I18n.get("error.title"),
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void copySelectedTp() {
        int viewRow = resultTable.getSelectedRow();
        if (viewRow < 0) {
            return;
        }
        int modelRow = resultTable.convertRowIndexToModel(viewRow);
        ResultRow r = tableModel.getRow(modelRow);
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(r.tpTarget),
                null);
        statusLabel.setText(I18n.get("status.copied", r.tpTarget));
    }
}
