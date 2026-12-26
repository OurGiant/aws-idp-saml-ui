package com.ourgiant.saml.gui;

import com.ourgiant.saml.ThemeManager;
import com.ourgiant.saml.core.ConfigManager;
import com.ourgiant.saml.core.DatabaseManager;
import com.ourgiant.saml.core.PasswordManager;
import com.ourgiant.saml.core.RegionChoices;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.util.HashSet;

/**
 * Configuration dialog for setting application options.
 */
public class ConfigurationDialog extends JDialog {
    private static final Logger logger = LoggerFactory.getLogger(ConfigurationDialog.class);

    private static final String[] BROWSERS = {"chrome", "firefox", "edge"};

    private final ConfigManager configManager;
    private final DatabaseManager databaseManager;
    private final PasswordManager passwordManager;
    private JSpinner durationSpinner;
    private JComboBox<Object> regionComboBox;
    private JTextField usernameField;
    private JCheckBox storePasswordCheckBox;
    private JButton forgetPasswordButton;
    private JSpinner passwordExpirationSpinner;
    private JComboBox<String> themeComboBox;
    private JComboBox<String> browserComboBox;
    private JCheckBox useFastPassCheckBox;
    private JCheckBox trayNotificationsCheckBox;
    private JComboBox<Integer> expiryWarningComboBox;
    private JCheckBox autoRenewPinnedProfilesCheckBox;
    private JCheckBox startMinimizedCheckBox;
    private JCheckBox showStartupTipsCheckBox;
    private JCheckBox writeRegionToAwsConfigCheckBox;
    private JCheckBox clearCredentialsOnExitCheckBox;
    private JButton forceRefreshButton;
    private JButton saveButton;
    private JButton cancelButton;

    public ConfigurationDialog(Frame parent, ConfigManager configManager, DatabaseManager databaseManager, PasswordManager passwordManager) {
        super(parent, "Configuration", true);
        this.configManager = configManager;
        this.databaseManager = databaseManager;
        this.passwordManager = passwordManager;

        initializeUI();
        loadCurrentSettings();
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(parent);
    }

    private void initializeUI() {
        setLayout(new BorderLayout());

        JPanel outerPanel = new JPanel(new GridBagLayout());
        outerPanel.setBorder(BorderFactory.createEmptyBorder(8, 8, 4, 8));

        GridBagConstraints outerGbc = new GridBagConstraints();
        outerGbc.fill = GridBagConstraints.HORIZONTAL;
        outerGbc.weightx = 1.0;
        outerGbc.gridx = 0;
        outerGbc.insets = new Insets(3, 0, 3, 0);

        outerGbc.gridy = 0; outerPanel.add(buildSessionSection(), outerGbc);
        outerGbc.gridy = 1; outerPanel.add(buildPasswordSection(), outerGbc);
        outerGbc.gridy = 2; outerPanel.add(buildAppearanceSection(), outerGbc);
        outerGbc.gridy = 3; outerPanel.add(buildBrowserSection(), outerGbc);
        outerGbc.gridy = 4; outerPanel.add(buildAuthSection(), outerGbc);
        outerGbc.gridy = 5; outerPanel.add(buildNotificationsSection(), outerGbc);
        outerGbc.gridy = 6; outerPanel.add(buildStartupSection(), outerGbc);
        outerGbc.gridy = 7; outerPanel.add(buildDataSection(), outerGbc);

        add(outerPanel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        saveButton = new JButton("Save");
        saveButton.setMnemonic(KeyEvent.VK_S);
        cancelButton = new JButton("Cancel");
        cancelButton.setMnemonic(KeyEvent.VK_C);
        saveButton.addActionListener(new SaveActionListener());
        cancelButton.addActionListener(e -> setVisible(false));
        buttonPanel.add(cancelButton);
        buttonPanel.add(saveButton);
        add(buttonPanel, BorderLayout.SOUTH);
    }

    private JPanel buildSessionSection() {
        JPanel panel = titledPanel("Session");
        GridBagConstraints gbc = sectionGbc();

        gbc.gridx = 0; gbc.gridy = 0;
        panel.add(new JLabel("Default duration (minutes):"), gbc);

        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0;
        durationSpinner = new JSpinner(new SpinnerNumberModel(
            databaseManager.getSessionDuration() / 60,
            databaseManager.getMinDuration() / 60,
            databaseManager.getMaxDuration() / 60,
            15
        ));
        durationSpinner.setToolTipText("How long requested AWS credentials remain valid before they expire. "
            + "A profile can override this in Manage Profiles → Edit.");
        panel.add(durationSpinner, gbc);

        // #254: [global] awsregion was only settable during first-run setup.
        gbc.gridx = 0; gbc.gridy = 1; gbc.fill = GridBagConstraints.NONE; gbc.weightx = 0;
        JLabel regionLabel = new JLabel("Default region:");
        regionLabel.setDisplayedMnemonic(KeyEvent.VK_D);
        panel.add(regionLabel, gbc);
        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0;
        java.util.List<Object> regionItems = new java.util.ArrayList<>();
        regionItems.add(NO_DEFAULT_REGION);
        regionItems.addAll(RegionChoices.ALL);
        regionComboBox = new JComboBox<>(regionItems.toArray());
        regionComboBox.setMaximumRowCount(16);
        regionComboBox.setToolTipText("The region for profiles that don't choose their own in Manage Profiles → Edit: "
            + "used for their AWS calls, ~/.aws/config region and where Open Console lands. Type a letter to jump.");
        regionLabel.setLabelFor(regionComboBox);
        panel.add(regionComboBox, gbc);

        return panel;
    }

    /** First region entry: no global default saved, so us-east-1 is used. */
    private static final String NO_DEFAULT_REGION = "Not set (us-east-1)";

    /** Selects the stored default region; an unlisted (e.g. hand-edited) value is kept as an extra entry. */
    private void selectRegion(String id) {
        if (id == null) {
            regionComboBox.setSelectedItem(NO_DEFAULT_REGION);
            return;
        }
        RegionChoices.Choice listed = RegionChoices.find(id);
        if (listed == null) {
            listed = new RegionChoices.Choice(id, "not in list");
            regionComboBox.addItem(listed);
        }
        regionComboBox.setSelectedItem(listed);
    }

    private String selectedRegionId() {
        return regionComboBox.getSelectedItem() instanceof RegionChoices.Choice choice ? choice.id() : null;
    }

    private JPanel buildPasswordSection() {
        JPanel panel = titledPanel("Password Storage");
        GridBagConstraints gbc = sectionGbc();

        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        storePasswordCheckBox = new JCheckBox("Store and use Okta password");
        storePasswordCheckBox.setMnemonic(KeyEvent.VK_T);
        storePasswordCheckBox.addActionListener(e -> updatePasswordExpirationEnabled());
        storePasswordCheckBox.setToolTipText("Securely cache your Okta password locally so you're not prompted for it every login");
        panel.add(storePasswordCheckBox, gbc);
        gbc.gridwidth = 1;

        gbc.gridx = 0; gbc.gridy = 1;
        panel.add(new JLabel("Expiration (minutes):"), gbc);

        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0;
        passwordExpirationSpinner = new JSpinner(new SpinnerNumberModel(
            databaseManager.getPasswordExpirationMinutes(), 15, 10080, 60
        ));
        passwordExpirationSpinner.setEnabled(false);
        passwordExpirationSpinner.setToolTipText("How long the stored password stays cached before you must re-enter it");
        panel.add(passwordExpirationSpinner, gbc);
        gbc.fill = GridBagConstraints.NONE; gbc.weightx = 0;

        gbc.gridx = 1; gbc.gridy = 2; gbc.anchor = GridBagConstraints.EAST;
        forgetPasswordButton = new JButton("Forget Password");
        forgetPasswordButton.setMnemonic(KeyEvent.VK_G);
        forgetPasswordButton.setEnabled(false);
        forgetPasswordButton.addActionListener(e -> forgetStoredPassword());
        forgetPasswordButton.setToolTipText("Clear the securely stored password immediately");
        panel.add(forgetPasswordButton, gbc);

        return panel;
    }

    private JPanel buildAppearanceSection() {
        JPanel panel = titledPanel("Appearance");
        GridBagConstraints gbc = sectionGbc();

        gbc.gridx = 0; gbc.gridy = 0;
        panel.add(new JLabel("Theme:"), gbc);

        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0;
        themeComboBox = new JComboBox<>();
        for (String theme : ThemeManager.getAvailableThemeNames()) {
            themeComboBox.addItem(theme);
        }
        themeComboBox.setToolTipText("Application color theme");
        panel.add(themeComboBox, gbc);

        return panel;
    }

    private JPanel buildBrowserSection() {
        JPanel panel = titledPanel("Browser");
        GridBagConstraints gbc = sectionGbc();

        gbc.gridx = 0; gbc.gridy = 0;
        panel.add(new JLabel("Browser:"), gbc);

        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0;
        browserComboBox = new JComboBox<>(BROWSERS);
        browserComboBox.setToolTipText("Browser used to drive the SAML login flow");
        panel.add(browserComboBox, gbc);

        return panel;
    }

    private JPanel buildAuthSection() {
        JPanel panel = titledPanel("Authentication");
        GridBagConstraints gbc = sectionGbc();

        // #254: [global] username was only settable during first-run setup.
        gbc.gridx = 0; gbc.gridy = 0;
        JLabel usernameLabel = new JLabel("Username:");
        usernameLabel.setDisplayedMnemonic(KeyEvent.VK_N);
        panel.add(usernameLabel, gbc);
        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0;
        usernameField = new JTextField(24);
        usernameField.setToolTipText("The username entered on your identity provider's login page. "
            + "A profile can set its own in ~/.aws/samlsts.");
        usernameLabel.setLabelFor(usernameField);
        panel.add(usernameField, gbc);
        gbc.fill = GridBagConstraints.NONE; gbc.weightx = 0;

        gbc.gridx = 0; gbc.gridy = 1; gbc.gridwidth = 2;
        useFastPassCheckBox = new JCheckBox("Use Okta FastPass");
        useFastPassCheckBox.setMnemonic(KeyEvent.VK_U);
        useFastPassCheckBox.setToolTipText("Attempt Okta FastPass (device-based) login before falling back to password entry");
        panel.add(useFastPassCheckBox, gbc);

        return panel;
    }

    private JPanel buildNotificationsSection() {
        JPanel panel = titledPanel("Notifications");
        GridBagConstraints gbc = sectionGbc();

        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        trayNotificationsCheckBox = new JCheckBox("Show tray notification before credentials expire");
        trayNotificationsCheckBox.setMnemonic(KeyEvent.VK_Y);
        boolean traySupported = SystemTray.isSupported();
        trayNotificationsCheckBox.setEnabled(traySupported);
        trayNotificationsCheckBox.setToolTipText(traySupported
            ? "Show a system tray notification when a profile's AWS credentials are about to expire (see the warning time below)"
            : "System tray is not available on this platform/environment");
        panel.add(trayNotificationsCheckBox, gbc);

        gbc.gridy = 1;
        autoRenewPinnedProfilesCheckBox = new JCheckBox("Automatically renew pinned profiles when expiring");
        autoRenewPinnedProfilesCheckBox.setMnemonic(KeyEvent.VK_R);
        autoRenewPinnedProfilesCheckBox.setToolTipText(
            "Silently refresh pinned profiles' credentials via headless browser login once they're expired "
                + "or expiring soon, without waiting for you to ask. A tray notification announces each "
                + "renewal attempt; if one fails (e.g. the login needs MFA), that profile isn't "
                + "tried again until you refresh it manually.");
        panel.add(autoRenewPinnedProfilesCheckBox, gbc);

        gbc.gridy = 2; gbc.gridwidth = 1;
        JLabel expiryWarningLabel = new JLabel("Warn when credentials expire within:");
        expiryWarningLabel.setDisplayedMnemonic(KeyEvent.VK_X); // W is "Add each profile's region"
        panel.add(expiryWarningLabel, gbc);
        gbc.gridx = 1;
        expiryWarningComboBox = new JComboBox<>(DatabaseManager.EXPIRY_WARNING_CHOICES.toArray(new Integer[0]));
        expiryWarningComboBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                return super.getListCellRendererComponent(list, value + " minutes", index, isSelected, cellHasFocus);
            }
        });
        expiryWarningComboBox.setToolTipText("How early a profile counts as \"expiring soon\": its status turns amber, "
            + "the tray notification fires, auto-renew kicks in, and Refresh Expiring/Expired includes it");
        expiryWarningLabel.setLabelFor(expiryWarningComboBox);
        panel.add(expiryWarningComboBox, gbc);

        return panel;
    }

    private JPanel buildStartupSection() {
        JPanel panel = titledPanel("Startup");
        GridBagConstraints gbc = sectionGbc();

        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        startMinimizedCheckBox = new JCheckBox("Start minimized to tray");
        startMinimizedCheckBox.setMnemonic(KeyEvent.VK_M);
        boolean traySupported = SystemTray.isSupported();
        startMinimizedCheckBox.setEnabled(traySupported);
        startMinimizedCheckBox.setToolTipText(traySupported
            ? "Skip showing the main window on launch; the app starts hidden in the system tray"
            : "System tray is not available on this platform/environment");
        panel.add(startMinimizedCheckBox, gbc);

        gbc.gridy = 1;
        showStartupTipsCheckBox = new JCheckBox("Show usage tips on startup");
        showStartupTipsCheckBox.setMnemonic(KeyEvent.VK_I);
        showStartupTipsCheckBox.setToolTipText("Show a tip about a feature that's easy to miss when the app opens. "
            + "Tips are always available from Help → Usage Tips.");
        panel.add(showStartupTipsCheckBox, gbc);

        return panel;
    }

    private JPanel buildDataSection() {
        JPanel panel = titledPanel("Data");
        GridBagConstraints gbc = sectionGbc();

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 1.0;
        writeRegionToAwsConfigCheckBox = new JCheckBox("Add each profile's region to ~/.aws/config");
        writeRegionToAwsConfigCheckBox.setMnemonic(KeyEvent.VK_W);
        writeRegionToAwsConfigCheckBox.setToolTipText(
            "After saving credentials, add a region line to the profile's section of the AWS CLI config file "
                + "if it has none, so 'aws --profile <name>' works without 'aws configure'. Existing regions "
                + "and everything else in the file are never changed.");
        panel.add(writeRegionToAwsConfigCheckBox, gbc);

        gbc.gridx = 1; gbc.gridy = 0; gbc.weightx = 0; gbc.anchor = GridBagConstraints.EAST;
        forceRefreshButton = new JButton("Force Refresh");
        forceRefreshButton.setMnemonic(KeyEvent.VK_F);
        forceRefreshButton.addActionListener(e -> forceRefreshProfiles());
        forceRefreshButton.setToolTipText("Immediately purge stored status for profiles no longer present in the samlsts config");
        panel.add(forceRefreshButton, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 1.0; gbc.anchor = GridBagConstraints.WEST;
        clearCredentialsOnExitCheckBox = new JCheckBox("Clear credentials when the app exits");
        clearCredentialsOnExitCheckBox.setMnemonic(KeyEvent.VK_L);
        clearCredentialsOnExitCheckBox.setToolTipText("On exit (including logging out or shutting down), remove this app's "
            + "profiles' credentials from ~/.aws/credentials, e.g. on a shared computer. Other entries in that file are "
            + "never touched. Can't run if the app crashes or is force-killed.");
        panel.add(clearCredentialsOnExitCheckBox, gbc);

        return panel;
    }

    private static JPanel titledPanel(String title) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder(title));
        return panel;
    }

    private static GridBagConstraints sectionGbc() {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.anchor = GridBagConstraints.WEST;
        return gbc;
    }

    private void updatePasswordExpirationEnabled() {
        passwordExpirationSpinner.setEnabled(storePasswordCheckBox.isSelected());
        boolean hasStoredPassword = !isEmpty(databaseManager.getConfig("okta_password"));
        forgetPasswordButton.setEnabled(hasStoredPassword);
    }

    private static boolean isEmpty(String s) {
        return s == null || s.isEmpty();
    }

    private void forgetStoredPassword() {
        int confirm = JOptionPane.showConfirmDialog(
            this,
            "Clear the stored Okta password? You will be prompted to enter it on next login.",
            "Forget Password",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
        );
        if (confirm == JOptionPane.YES_OPTION) {
            passwordManager.clearPassword();
            forgetPasswordButton.setEnabled(false);
            logger.info("Stored password cleared by user");
            JOptionPane.showMessageDialog(this, "Stored password cleared.", "Done", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void forceRefreshProfiles() {
        int confirm = JOptionPane.showConfirmDialog(
            this,
            "Immediately remove stored status for any profile no longer present in the samlsts config?\n" +
                "This normally happens automatically after a grace period; this forces it now.",
            "Force Refresh",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
        );
        if (confirm == JOptionPane.YES_OPTION) {
            int pruned = databaseManager.reconcileProfiles(
                new HashSet<>(configManager.getAvailableProfiles()), true);
            logger.info("Force refresh pruned {} stale profile(s) from the database", pruned);
            JOptionPane.showMessageDialog(this,
                pruned == 0
                    ? "No stale profiles found."
                    : "Removed stored status for " + pruned + " stale profile(s).",
                "Done",
                JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void loadCurrentSettings() {
        int currentDurationMinutes = databaseManager.getSessionDuration() / 60;
        durationSpinner.setValue(currentDurationMinutes);

        storePasswordCheckBox.setSelected(databaseManager.getConfig("store_password_enabled") != null &&
                                          databaseManager.getConfig("store_password_enabled").equalsIgnoreCase("true"));
        passwordExpirationSpinner.setValue(databaseManager.getPasswordExpirationMinutes());

        themeComboBox.setSelectedItem(databaseManager.getTheme());

        browserComboBox.setSelectedItem(configManager.getBrowserType());

        String username = configManager.getDefaultUsername();
        usernameField.setText(username != null ? username : "");
        selectRegion(configManager.getExplicitAwsRegion(null));

        useFastPassCheckBox.setSelected(databaseManager.getFastPassEnabled());

        trayNotificationsCheckBox.setSelected(databaseManager.getTrayNotificationsEnabled());

        autoRenewPinnedProfilesCheckBox.setSelected(databaseManager.getAutoRenewPinnedProfilesEnabled());

        expiryWarningComboBox.setSelectedItem(databaseManager.getExpiryWarningMinutes());

        startMinimizedCheckBox.setSelected(databaseManager.getStartMinimizedToTray());

        showStartupTipsCheckBox.setSelected(databaseManager.getShowStartupTips());

        writeRegionToAwsConfigCheckBox.setSelected(databaseManager.getWriteRegionToAwsConfigEnabled());
        clearCredentialsOnExitCheckBox.setSelected(databaseManager.getClearCredentialsOnExit());

        updatePasswordExpirationEnabled();
    }

    private class SaveActionListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            String username = usernameField.getText().trim();
            if (username.isEmpty()) {
                JOptionPane.showMessageDialog(ConfigurationDialog.this,
                    "Enter the username you sign in to your identity provider with.",
                    "Username Required",
                    JOptionPane.WARNING_MESSAGE);
                usernameField.requestFocusInWindow();
                return;
            }
            try {
                String region = selectedRegionId();
                // Only rewrite samlsts when these actually changed.
                if (!username.equals(configManager.getDefaultUsername())
                        || !java.util.Objects.equals(region, configManager.getExplicitAwsRegion(null))) {
                    configManager.saveGlobalSettings(username, region);
                }

                int durationMinutes = (Integer) durationSpinner.getValue();
                int durationSeconds = durationMinutes * 60;
                databaseManager.setSessionDuration(durationSeconds);

                int passwordExpirationMinutes = (Integer) passwordExpirationSpinner.getValue();
                databaseManager.setPasswordExpirationMinutes(passwordExpirationMinutes);

                boolean storePassword = storePasswordCheckBox.isSelected();
                passwordManager.setPasswordStorageEnabled(storePassword);

                String selectedTheme = (String) themeComboBox.getSelectedItem();
                databaseManager.setTheme(selectedTheme);

                String selectedBrowser = (String) browserComboBox.getSelectedItem();
                databaseManager.setBrowser(selectedBrowser);

                boolean useFastPass = useFastPassCheckBox.isSelected();
                databaseManager.setFastPassEnabled(useFastPass);

                boolean trayNotificationsEnabled = trayNotificationsCheckBox.isSelected();
                databaseManager.setTrayNotificationsEnabled(trayNotificationsEnabled);

                boolean autoRenewPinnedProfiles = autoRenewPinnedProfilesCheckBox.isSelected();
                databaseManager.setAutoRenewPinnedProfilesEnabled(autoRenewPinnedProfiles);

                databaseManager.setExpiryWarningMinutes((Integer) expiryWarningComboBox.getSelectedItem());

                boolean startMinimized = startMinimizedCheckBox.isSelected();
                databaseManager.setStartMinimizedToTray(startMinimized);

                databaseManager.setShowStartupTips(showStartupTipsCheckBox.isSelected());

                boolean writeRegionToAwsConfig = writeRegionToAwsConfigCheckBox.isSelected();
                databaseManager.setWriteRegionToAwsConfigEnabled(writeRegionToAwsConfig);
                databaseManager.setClearCredentialsOnExit(clearCredentialsOnExitCheckBox.isSelected());

                logger.info("Configuration saved: session_duration = {} seconds, store_password = {}, password_expiration = {} minutes, theme = {}, browser = {}, use_fastpass = {}, tray_notifications = {}, auto_renew_pinned_profiles = {}, start_minimized_to_tray = {}, write_region_to_aws_config = {}",
                    durationSeconds, storePassword, passwordExpirationMinutes, selectedTheme, selectedBrowser, useFastPass, trayNotificationsEnabled, autoRenewPinnedProfiles, startMinimized, writeRegionToAwsConfig);

                // Apply theme immediately — ThemeManager refreshes all open windows,
                // including this dialog, so it re-themes live.
                if (!ThemeManager.applyTheme(selectedTheme)) {
                    logger.warn("Failed to apply theme immediately: {}", selectedTheme);
                }

                JOptionPane.showMessageDialog(ConfigurationDialog.this,
                    "Configuration saved successfully!",
                    "Success",
                    JOptionPane.INFORMATION_MESSAGE);

                setVisible(false);
            } catch (Exception ex) {
                logger.error("Failed to save configuration", ex);
                JOptionPane.showMessageDialog(ConfigurationDialog.this,
                    "Failed to save configuration: " + ex.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}