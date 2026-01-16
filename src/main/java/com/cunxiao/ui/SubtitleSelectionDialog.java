package com.cunxiao.ui;

import com.cunxiao.model.SubtitleSearchResult;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.util.List;

/**
 * 字幕选择对话框
 * 显示搜索结果列表供用户选择
 */
public class SubtitleSelectionDialog extends JDialog {

    private JTable resultTable;
    private SubtitleTableModel tableModel;
    private SubtitleSearchResult selectedResult;
    private boolean confirmed;

    public SubtitleSelectionDialog(Frame parent, List<SubtitleSearchResult> results) {
        super(parent, "选择字幕", true);
        initComponents(results);
        pack();
        setLocationRelativeTo(parent);
    }

    private void initComponents(List<SubtitleSearchResult> results) {
        setLayout(new BorderLayout(10, 10));
        setPreferredSize(new Dimension(700, 400));

        // 提示标签
        JLabel hintLabel = new JLabel("请选择要下载的字幕：");
        hintLabel.setBorder(BorderFactory.createEmptyBorder(10, 10, 5, 10));
        add(hintLabel, BorderLayout.NORTH);

        // 表格
        tableModel = new SubtitleTableModel(results);
        resultTable = new JTable(tableModel);
        resultTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        resultTable.setRowHeight(25);
        resultTable.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        resultTable.getTableHeader().setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));

        // 列宽设置
        resultTable.getColumnModel().getColumn(0).setPreferredWidth(350);
        resultTable.getColumnModel().getColumn(1).setPreferredWidth(100);
        resultTable.getColumnModel().getColumn(2).setPreferredWidth(80);

        // 居中渲染评分列
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        resultTable.getColumnModel().getColumn(2).setCellRenderer(centerRenderer);

        JScrollPane scrollPane = new JScrollPane(resultTable);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        add(scrollPane, BorderLayout.CENTER);

        // 按钮面板
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        JButton confirmButton = new JButton("确定");
        JButton cancelButton = new JButton("取消");

        confirmButton.setPreferredSize(new Dimension(80, 30));
        cancelButton.setPreferredSize(new Dimension(80, 30));

        confirmButton.addActionListener(e -> {
            int selectedRow = resultTable.getSelectedRow();
            if (selectedRow >= 0) {
                selectedResult = tableModel.getResultAt(selectedRow);
                confirmed = true;
                dispose();
            } else {
                JOptionPane.showMessageDialog(this,
                        "请先选择一个字幕",
                        "提示",
                        JOptionPane.WARNING_MESSAGE);
            }
        });

        cancelButton.addActionListener(e -> {
            confirmed = false;
            dispose();
        });

        buttonPanel.add(confirmButton);
        buttonPanel.add(cancelButton);
        add(buttonPanel, BorderLayout.SOUTH);

        // 默认选中第一行
        if (results != null && !results.isEmpty()) {
            resultTable.setRowSelectionInterval(0, 0);
        }
    }

    /**
     * 获取选中的字幕结果
     */
    public SubtitleSearchResult getSelectedResult() {
        return selectedResult;
    }

    /**
     * 是否确认选择
     */
    public boolean isConfirmed() {
        return confirmed;
    }

    /**
     * 表格数据模型
     */
    private static class SubtitleTableModel extends AbstractTableModel {
        private static final String[] COLUMN_NAMES = {"字幕名称", "类型", "评分"};
        private final List<SubtitleSearchResult> results;

        public SubtitleTableModel(List<SubtitleSearchResult> results) {
            this.results = results;
        }

        @Override
        public int getRowCount() {
            return results != null ? results.size() : 0;
        }

        @Override
        public int getColumnCount() {
            return COLUMN_NAMES.length;
        }

        @Override
        public String getColumnName(int column) {
            return COLUMN_NAMES[column];
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            SubtitleSearchResult result = results.get(rowIndex);
            switch (columnIndex) {
                case 0:
                    return result.getNativeName();
                case 1:
                    return result.getSubtype();
                case 2:
                    return result.getVoteScore();
                default:
                    return null;
            }
        }

        public SubtitleSearchResult getResultAt(int row) {
            return results.get(row);
        }
    }
}
