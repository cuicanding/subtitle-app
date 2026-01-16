package com.cunxiao.ui;

import com.cunxiao.model.MediaInfo;
import com.cunxiao.model.MediaType;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.Calendar;

/**
 * 媒体信息输入面板
 * 用于输入媒体名称、年份/季数和类型
 */
public class MediaInfoPanel extends JPanel {

    private JTextField nameField;
    private JComboBox<Integer> yearComboBox;
    private JComboBox<String> seasonComboBox;
    private JRadioButton movieRadio;
    private JRadioButton tvSeriesRadio;
    private ButtonGroup typeGroup;
    
    private JLabel yearLabel;
    private JLabel seasonLabel;

    public MediaInfoPanel() {
        initComponents();
    }

    private void initComponents() {
        setLayout(new GridBagLayout());
        setBorder(BorderFactory.createTitledBorder("媒体信息"));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.WEST;

        // 第一行：媒体类型（放到最前面）
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.NONE;
        add(new JLabel("媒体类型:"), gbc);

        gbc.gridx = 1;
        JPanel typePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        movieRadio = new JRadioButton("电影", true);
        tvSeriesRadio = new JRadioButton("电视剧");
        typeGroup = new ButtonGroup();
        typeGroup.add(movieRadio);
        typeGroup.add(tvSeriesRadio);
        typePanel.add(movieRadio);
        typePanel.add(tvSeriesRadio);
        add(typePanel, gbc);

        // 第二行：媒体名称
        gbc.gridx = 0;
        gbc.gridy = 1;
        add(new JLabel("媒体名称:"), gbc);

        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        nameField = new JTextField(20);
        nameField.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        add(nameField, gbc);

        // 第三行：年份（始终显示）
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.fill = GridBagConstraints.NONE;
        gbc.weightx = 0;
        yearLabel = new JLabel("年份:");
        add(yearLabel, gbc);

        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        yearComboBox = new JComboBox<>();
        int currentYear = Calendar.getInstance().get(Calendar.YEAR);
        // 从当前年份到1950年
        for (int year = currentYear + 2; year >= 1950; year--) {
            yearComboBox.addItem(year);
        }
        yearComboBox.setSelectedItem(currentYear);
        add(yearComboBox, gbc);

        // 第四行：季数选择器（电视剧时显示）
        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.fill = GridBagConstraints.NONE;
        seasonLabel = new JLabel("季数:");
        seasonLabel.setVisible(false);
        add(seasonLabel, gbc);

        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        seasonComboBox = new JComboBox<>();
        seasonComboBox.addItem("不选择");
        for (int i = 1; i <= 99; i++) {
            seasonComboBox.addItem(String.format("%02d", i));
        }
        seasonComboBox.setSelectedIndex(0);
        seasonComboBox.setVisible(false);
        add(seasonComboBox, gbc);

        // 添加类型切换监听器
        ActionListener typeListener = e -> updateVisibility();
        movieRadio.addActionListener(typeListener);
        tvSeriesRadio.addActionListener(typeListener);
    }

    /**
     * 根据媒体类型更新组件可见性
     */
    private void updateVisibility() {
        boolean isTvSeries = tvSeriesRadio.isSelected();
        // 年份始终显示
        yearLabel.setVisible(true);
        yearComboBox.setVisible(true);
        // 季数只在电视剧时显示
        seasonLabel.setVisible(isTvSeries);
        seasonComboBox.setVisible(isTvSeries);
        revalidate();
        repaint();
    }

    /**
     * 获取媒体信息
     */
    public MediaInfo getMediaInfo() {
        MediaInfo info = new MediaInfo();
        info.setName(nameField.getText().trim());
        info.setType(movieRadio.isSelected() ? MediaType.MOVIE : MediaType.TV_SERIES);
        info.setYear((Integer) yearComboBox.getSelectedItem());
        
        if (tvSeriesRadio.isSelected()) {
            // 电视剧：设置季数
            int seasonIndex = seasonComboBox.getSelectedIndex();
            if (seasonIndex > 0) {
                info.setSeason(seasonIndex); // 索引1对应季数01
            }
        }
        return info;
    }

    /**
     * 获取媒体名称
     */
    public String getMediaName() {
        return nameField.getText().trim();
    }

    /**
     * 获取年份
     */
    public int getYear() {
        return (Integer) yearComboBox.getSelectedItem();
    }

    /**
     * 获取季数
     * @return 季数，如果未选择返回null
     */
    public Integer getSeason() {
        int seasonIndex = seasonComboBox.getSelectedIndex();
        if (seasonIndex > 0) {
            return seasonIndex; // 索引1对应季数01
        }
        return null;
    }

    /**
     * 获取媒体类型
     */
    public MediaType getMediaType() {
        return movieRadio.isSelected() ? MediaType.MOVIE : MediaType.TV_SERIES;
    }

    /**
     * 验证输入
     * @return 错误信息，如果验证通过返回null
     */
    public String validateInput() {
        if (nameField.getText().trim().isEmpty()) {
            return "请输入媒体名称";
        }
        return null;
    }

    /**
     * 清空输入
     */
    public void clear() {
        nameField.setText("");
        yearComboBox.setSelectedItem(Calendar.getInstance().get(Calendar.YEAR));
        seasonComboBox.setSelectedIndex(0);
        movieRadio.setSelected(true);
        updateVisibility();
    }
}
