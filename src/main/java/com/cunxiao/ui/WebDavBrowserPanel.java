package com.cunxiao.ui;

import com.cunxiao.config.AppConfig;
import com.cunxiao.service.WebDavService;
import com.github.sardine.DavResource;

import javax.swing.*;
import javax.swing.event.TreeExpansionEvent;
import javax.swing.event.TreeWillExpandListener;
import javax.swing.tree.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * WebDAV目录浏览面板
 * 用于浏览和选择远程WebDAV服务器目录
 */
public class WebDavBrowserPanel extends JPanel {

    // 默认路径
    private static final String DEFAULT_PATH = "/F盘/Medias";

    private JTree tree;
    private DefaultTreeModel treeModel;
    private DefaultMutableTreeNode rootNode;
    private JTextField selectedPathField;
    private JTextField searchField;
    private JLabel statusLabel;
    private JButton refreshButton;
    private WebDavService webDavService;
    private String selectedPath = DEFAULT_PATH;
    private boolean listingSupported = true;
    
    // 缓存两层目录结构：路径 -> 名称
    private List<FolderItem> allFolders = new ArrayList<>();
    
    // 默认搜索关键字提供者
    private java.util.function.Supplier<String> defaultKeywordSupplier;

    // 文件夹项（包含路径和名称）
    private static class FolderItem {
        String path;      // 完整路径
        String name;      // 显示名称
        String parent;    // 父目录名称
        int level;        // 层级 (1 或 2)
        
        FolderItem(String path, String name, String parent, int level) {
            this.path = path;
            this.name = name;
            this.parent = parent;
            this.level = level;
        }
    }

    public WebDavBrowserPanel() {
        webDavService = new WebDavService();
        initComponents();
    }

    private void initComponents() {
        setLayout(new BorderLayout(5, 5));
        setBorder(BorderFactory.createTitledBorder("远程目录 (WebDAV)"));
        setPreferredSize(new Dimension(400, 350));

        // 顶部工具栏
        JPanel toolPanel = new JPanel(new BorderLayout(5, 0));
        
        // 左侧状态
        JPanel statusPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        statusLabel = new JLabel("未连接");
        refreshButton = new JButton("刷新");
        refreshButton.setEnabled(false);
        refreshButton.addActionListener(e -> refresh());
        statusPanel.add(statusLabel);
        statusPanel.add(refreshButton);
        
        // 右侧搜索框
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 3, 0));
        searchPanel.add(new JLabel("搜索:"));
        searchField = new JTextField(10);
        searchField.setToolTipText("搜索电影/电视剧名称，按回车确认");
        searchField.addActionListener(e -> searchFolders());
        searchPanel.add(searchField);
        
        JButton searchButton = new JButton("搜");
        searchButton.setMargin(new Insets(2, 4, 2, 4));
        searchButton.addActionListener(e -> searchFolders());
        searchPanel.add(searchButton);
        
        JButton clearButton = new JButton("清");
        clearButton.setMargin(new Insets(2, 4, 2, 4));
        clearButton.addActionListener(e -> clearSearch());
        searchPanel.add(clearButton);
        
        toolPanel.add(statusPanel, BorderLayout.WEST);
        toolPanel.add(searchPanel, BorderLayout.EAST);

        // 目录树
        rootNode = new DefaultMutableTreeNode("未连接");
        treeModel = new DefaultTreeModel(rootNode);
        tree = new JTree(treeModel);
        tree.setRootVisible(true);
        tree.setShowsRootHandles(true);
        tree.getSelectionModel().setSelectionMode(TreeSelectionModel.SINGLE_TREE_SELECTION);

        // 树节点展开监听器（懒加载）
        tree.addTreeWillExpandListener(new TreeWillExpandListener() {
            @Override
            public void treeWillExpand(TreeExpansionEvent event) throws ExpandVetoException {
                if (listingSupported) {
                    DefaultMutableTreeNode node = (DefaultMutableTreeNode) event.getPath().getLastPathComponent();
                    loadChildren(node);
                }
            }

            @Override
            public void treeWillCollapse(TreeExpansionEvent event) throws ExpandVetoException {
            }
        });

        // 树选择监听器
        tree.addTreeSelectionListener(e -> {
            if (listingSupported) {
                TreePath path = e.getPath();
                if (path != null) {
                    selectedPath = buildPath(path);
                    selectedPathField.setText(selectedPath);
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(tree);
        scrollPane.setPreferredSize(new Dimension(400, 260));

        // 底部显示选择的路径（可编辑）
        JPanel bottomPanel = new JPanel(new BorderLayout(5, 0));
        bottomPanel.add(new JLabel("目标路径:"), BorderLayout.WEST);
        selectedPathField = new JTextField(DEFAULT_PATH);
        selectedPathField.setEditable(true);
        selectedPathField.setToolTipText("可直接输入目标路径");
        selectedPathField.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                selectedPath = selectedPathField.getText().trim();
                if (!selectedPath.isEmpty() && !selectedPath.startsWith("/")) {
                    selectedPath = "/" + selectedPath;
                    selectedPathField.setText(selectedPath);
                }
            }
        });
        bottomPanel.add(selectedPathField, BorderLayout.CENTER);

        add(toolPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);
    }

    /**
     * 搜索文件夹（在两层目录中搜索）
     */
    private void searchFolders() {
        String keyword = searchField.getText().trim().toLowerCase();
        
        // 如果搜索框为空，使用默认关键字
        if (keyword.isEmpty() && defaultKeywordSupplier != null) {
            String defaultKeyword = defaultKeywordSupplier.get();
            if (defaultKeyword != null && !defaultKeyword.trim().isEmpty()) {
                keyword = defaultKeyword.trim().toLowerCase();
                searchField.setText(defaultKeyword.trim());
            }
        }
        
        if (keyword.isEmpty()) {
            clearSearch();
            return;
        }
        
        // 搜索匹配的文件夹
        List<FolderItem> matches = new ArrayList<>();
        for (FolderItem item : allFolders) {
            if (item.name.toLowerCase().contains(keyword)) {
                matches.add(item);
            }
        }
        
        if (matches.isEmpty()) {
            JOptionPane.showMessageDialog(this, 
                    "未找到匹配 \"" + keyword + "\" 的文件夹", 
                    "搜索结果", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        
        // 构建搜索结果树
        DefaultMutableTreeNode searchRoot = new DefaultMutableTreeNode("搜索结果: " + keyword);
        
        for (FolderItem item : matches) {
            // 显示格式：父目录/名称
            String displayName = item.level == 1 ? item.name : item.parent + "/" + item.name;
            DefaultMutableTreeNode node = new DefaultMutableTreeNode(new SearchResultNode(displayName, item.path));
            node.add(new DefaultMutableTreeNode("加载中..."));
            searchRoot.add(node);
        }
        
        treeModel.setRoot(searchRoot);
        tree.expandRow(0);
        
        // 更新状态
        statusLabel.setText("找到 " + matches.size() + " 个结果");
    }

    /**
     * 搜索结果节点（包含显示名和实际路径）
     */
    private static class SearchResultNode {
        String displayName;
        String path;
        
        SearchResultNode(String displayName, String path) {
            this.displayName = displayName;
            this.path = path;
        }
        
        @Override
        public String toString() {
            return displayName;
        }
    }

    /**
     * 清除搜索，恢复原始树
     */
    private void clearSearch() {
        searchField.setText("");
        statusLabel.setText("已连接");
        loadDefaultPath();
    }

    /**
     * 设置默认搜索关键字提供者
     * 当搜索框为空时，会调用此提供者获取默认关键字
     */
    public void setDefaultKeywordSupplier(java.util.function.Supplier<String> supplier) {
        this.defaultKeywordSupplier = supplier;
    }

    /**
     * 自动连接到WebDAV服务器（使用保存的配置）
     */
    public void autoConnect() {
        AppConfig config = AppConfig.getInstance();
        String url = config.getWebDavUrl();
        String username = config.getWebDavUsername();
        String password = config.getWebDavPassword();

        statusLabel.setText("连接中...");

        SwingWorker<Boolean, Void> worker = new SwingWorker<Boolean, Void>() {
            private String errorMessage;

            @Override
            protected Boolean doInBackground() {
                try {
                    webDavService.connect(url, username, password);
                    return true;
                } catch (Exception e) {
                    errorMessage = e.getMessage();
                    return false;
                }
            }

            @Override
            protected void done() {
                try {
                    if (get()) {
                        statusLabel.setText("已连接");
                        refreshButton.setEnabled(true);
                        loadDefaultPath();
                        // 后台加载两层目录用于搜索
                        loadTwoLevelsForSearch();
                    } else {
                        statusLabel.setText("连接失败");
                        JOptionPane.showMessageDialog(WebDavBrowserPanel.this,
                                "连接失败: " + errorMessage,
                                "错误", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (Exception e) {
                    statusLabel.setText("连接失败");
                }
            }
        };
        worker.execute();
    }

    /**
     * 后台加载两层目录结构用于搜索
     */
    private void loadTwoLevelsForSearch() {
        SwingWorker<Void, Void> worker = new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                allFolders.clear();
                try {
                    // 加载第一层
                    List<DavResource> level1 = webDavService.listDirectories(DEFAULT_PATH);
                    for (DavResource res1 : level1) {
                        if (res1.isDirectory()) {
                            String name1 = res1.getName();
                            if (name1 == null || name1.isEmpty() || name1.equals("Medias")) {
                                continue;
                            }
                            String path1 = DEFAULT_PATH + "/" + name1;
                            allFolders.add(new FolderItem(path1, name1, "", 1));
                            
                            // 加载第二层
                            try {
                                List<DavResource> level2 = webDavService.listDirectories(path1);
                                for (DavResource res2 : level2) {
                                    if (res2.isDirectory()) {
                                        String name2 = res2.getName();
                                        if (name2 == null || name2.isEmpty() || name2.equals(name1)) {
                                            continue;
                                        }
                                        String path2 = path1 + "/" + name2;
                                        allFolders.add(new FolderItem(path2, name2, name1, 2));
                                    }
                                }
                            } catch (Exception e) {
                                // 忽略单个目录加载失败
                            }
                        }
                    }
                } catch (Exception e) {
                    // 忽略
                }
                return null;
            }

            @Override
            protected void done() {
                // 搜索索引构建完成
            }
        };
        worker.execute();
    }

    /**
     * 加载默认路径 /F盘/Medias
     */
    private void loadDefaultPath() {
        listingSupported = true;
        searchField.setText("");

        try {
            rootNode = new DefaultMutableTreeNode(DEFAULT_PATH);
            
            List<DavResource> resources = webDavService.listDirectories(DEFAULT_PATH);
            for (DavResource resource : resources) {
                if (resource.isDirectory()) {
                    String name = resource.getName();
                    if (name == null || name.isEmpty() || name.equals("Medias")) {
                        continue;
                    }
                    DefaultMutableTreeNode childNode = new DefaultMutableTreeNode(name);
                    childNode.add(new DefaultMutableTreeNode("加载中..."));
                    rootNode.add(childNode);
                }
            }
            
            treeModel.setRoot(rootNode);
            tree.expandRow(0);
            
            selectedPath = DEFAULT_PATH;
            selectedPathField.setText(DEFAULT_PATH);
            
        } catch (Exception e) {
            loadRootDirectory();
        }
    }

    /**
     * 加载根目录
     */
    private void loadRootDirectory() {
        listingSupported = true;
        searchField.setText("");

        try {
            rootNode = new DefaultMutableTreeNode("/");
            
            List<DavResource> resources = webDavService.listDirectories("/");
            for (DavResource resource : resources) {
                if (resource.isDirectory()) {
                    String name = resource.getName();
                    if (name == null || name.isEmpty() || name.equals("/")) {
                        continue;
                    }
                    DefaultMutableTreeNode childNode = new DefaultMutableTreeNode(name);
                    childNode.add(new DefaultMutableTreeNode("加载中..."));
                    rootNode.add(childNode);
                }
            }
            
            treeModel.setRoot(rootNode);
            tree.expandRow(0);
        } catch (Exception e) {
            listingSupported = false;
            rootNode = new DefaultMutableTreeNode("(无法浏览目录)");
            rootNode.add(new DefaultMutableTreeNode("请在下方直接输入目标路径"));
            treeModel.setRoot(rootNode);
        }
    }

    /**
     * 加载子目录
     */
    private void loadChildren(DefaultMutableTreeNode node) {
        if (!listingSupported) {
            return;
        }
        
        // 检查是否已加载
        if (node.getChildCount() == 1) {
            DefaultMutableTreeNode child = (DefaultMutableTreeNode) node.getChildAt(0);
            String childName = child.getUserObject().toString();
            if (!"加载中...".equals(childName)) {
                return;
            }
        } else if (node.getChildCount() > 0) {
            DefaultMutableTreeNode firstChild = (DefaultMutableTreeNode) node.getChildAt(0);
            if (!"加载中...".equals(firstChild.getUserObject().toString())) {
                return;
            }
        }

        // 构建路径
        String path = buildPath(new TreePath(node.getPath()));

        try {
            node.removeAllChildren();
            List<DavResource> resources = webDavService.listDirectories(path);
            for (DavResource resource : resources) {
                if (resource.isDirectory()) {
                    String name = resource.getName();
                    if (name == null || name.isEmpty() || name.equals(getNodeName(node))) {
                        continue;
                    }
                    DefaultMutableTreeNode childNode = new DefaultMutableTreeNode(name);
                    childNode.add(new DefaultMutableTreeNode("加载中..."));
                    node.add(childNode);
                }
            }
            treeModel.reload(node);
        } catch (Exception e) {
            node.removeAllChildren();
            treeModel.reload(node);
        }
    }

    /**
     * 获取节点名称
     */
    private String getNodeName(DefaultMutableTreeNode node) {
        Object obj = node.getUserObject();
        return obj != null ? obj.toString() : "";
    }

    /**
     * 从TreePath构建路径字符串
     */
    private String buildPath(TreePath treePath) {
        Object[] path = treePath.getPath();
        StringBuilder sb = new StringBuilder();
        
        for (int i = 0; i < path.length; i++) {
            DefaultMutableTreeNode node = (DefaultMutableTreeNode) path[i];
            Object userObj = node.getUserObject();
            
            // 处理搜索结果节点
            if (userObj instanceof SearchResultNode) {
                return ((SearchResultNode) userObj).path;
            }
            
            String name = userObj.toString();
            
            if (i == 0) {
                if (name.startsWith("/")) {
                    sb.append(name);
                } else if (name.startsWith("搜索结果")) {
                    // 搜索结果根节点，跳过
                    continue;
                } else if (!"/".equals(name)) {
                    sb.append("/").append(name);
                }
            } else {
                if (!name.startsWith("(") && !"加载中...".equals(name)) {
                    sb.append("/").append(name);
                }
            }
        }
        
        return sb.length() == 0 ? "/" : sb.toString();
    }

    /**
     * 刷新目录
     */
    private void refresh() {
        if (webDavService.isConnected()) {
            loadDefaultPath();
            loadTwoLevelsForSearch();
        }
    }

    /**
     * 获取选择的远程路径
     */
    public String getSelectedPath() {
        String inputPath = selectedPathField.getText().trim();
        if (!inputPath.isEmpty()) {
            if (!inputPath.startsWith("/")) {
                inputPath = "/" + inputPath;
            }
            return inputPath;
        }
        return selectedPath;
    }

    /**
     * 获取WebDAV服务
     */
    public WebDavService getWebDavService() {
        return webDavService;
    }

    /**
     * 检查是否已连接
     */
    public boolean isConnected() {
        return webDavService.isConnected();
    }
}
