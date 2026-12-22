/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package erp.swap.form;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import erp.client.SClientInterface;
import erp.data.SDataConstants;
import erp.data.SDataConstantsSys;
import erp.data.SDataReadDescriptions;
import erp.data.SDataUtilities;
import erp.lib.SLibConstants;
import erp.mbps.data.SDataBizPartner;
import erp.mcfg.data.SCfgUtils;
import erp.mcfg.data.SDataParamsCompany;
import erp.mfin.data.SDataAccount;
import erp.mfin.data.SDataAccountCash;
import erp.mfin.data.SDataFacilityRec;
import erp.mfin.data.SDataRecord;
import erp.mfin.data.SDataRecordEntry;
import erp.mfin.data.SFinAccountUtilities;
import erp.mfin.form.SDialogRecordPicker;
import erp.mfin.form.SFinRecordEntry;
import erp.mfin.form.SFinRecordUtils;
import erp.mfin.form.SFormRecord;
import erp.mod.SModConsts;
import erp.mod.cfg.utils.SAuthJsonUtils;
import erp.mtrn.form.SDialogDpsFinder;
import erp.redis.SLockUtils;
import erp.swap.SHttpConsts;
import erp.swap.SSwapConsts;
import erp.swap.utils.SAvoUtils;
import erp.swap.utils.SExportUtils;
import erp.swap.utils.SServicesUtils;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.Vector;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import sa.lib.SLibTimeUtils;
import sa.lib.SLibUtils;
import sa.lib.db.SDbRegistry;
import sa.lib.grid.SGridColumnForm;
import sa.lib.grid.SGridConsts;
import sa.lib.grid.SGridPaneForm;
import sa.lib.grid.SGridRow;
import sa.lib.gui.SGuiClient;
import sa.lib.gui.SGuiConsts;
import sa.lib.gui.SGuiUtils;
import sa.lib.gui.SGuiValidation;
import sa.lib.gui.bean.SBeanFormDialog;
import sa.lib.srv.SLock;

/**
 * Importación de semanas de bodegas aguacate
 *
 * @author Adrián Avilés
 */
public class SDialogImportProcurementFacility extends SBeanFormDialog implements ActionListener, ListSelectionListener {
    
    protected String msCompanyName;
    protected int mnShowingDocsMode;
    protected SGridPaneForm moImportationsGrid;
    protected SDialogDpsFinder moDialogDpsFinder;
    protected ArrayList<SImportProcurementFacility> maImportedDocuments;
    protected ArrayList<SImportAccountingAccount> maImportedAccountingaccount;
    protected ArrayList<SImportCostCenter> maImportedCostCenter;
    protected ArrayList<SImportItems> maImportedItems;
    protected String msSyncUrlGetProcurementFacilities;
    protected String msSyncUrlGetLAccountingAccount;
    protected String msSyncUrlGetLCostCenter;
    protected String msSyncUrlGetLItems;
    protected String msSyncUrlGetMovements;
    protected String msSyncUrlPostToggleAccounting;
    protected PreparedStatement moPrepStatToCountImports;
    protected PreparedStatement moPrepStatToGetDpsKeyByDocData;
    protected JLabel jlStatus;
    protected boolean mbAllowLinkGreaterInvoices;
    protected boolean mbDocumentsBeingUpdated;
    protected boolean mbExportPaymentRequests;
    protected String sAmeToken;
    private erp.swap.form.SDialogImportWeekProcurementFacility moDialogImportWeekProcurementFacility;
    private erp.mfin.form.SDialogRecordPicker moDialogRecordPicker;
    private SDataRecord moCurrentRecord;
    protected ArrayList<SImportWeekMovProcurementFacility> maWeekMovProcurementFacility;
    protected ArrayList<SImportedBatchWeekMovProcurementFacility> maBatchWeekMovProcurementFacility;
    
    private SFinRecordEntry moFinRecordEntry;
    
    private boolean mbCanToAccount;
    private String msErrorMessageToAccount;
    List<SImportProcurementFacility> arrfacilities;
    List<SDataFacilityRec> arrDataFacilityRec;
    private java.util.HashMap<java.lang.String, sa.lib.srv.SLock> moRecordSLocksMap;
    
    /** Nombre y tasa de los impuestos seleccionados en los movimientos (traslados y retenciones). */
    private SWeekTaxCatalog moTaxCatalog;

    protected boolean showMessageGetWeeks;
    
    /**
     * Cuentas contables de impuestos ([cuenta, cuenta de mayor]) obtenidas con SFinAccountUtilities.obtainTaxAccountId,
     * por clave de impuesto y fecha (ver getTaxAccountCacheKey), para no consultarlas en cada renglón.
     */
    private final HashMap<String, SDataAccount[]> moTaxAccounts = new HashMap<>();
    /** Errores al obtener cuentas contables de impuestos, por clave de impuesto y fecha. */
    private final HashMap<String, String> moTaxAccountFailures = new HashMap<>();
    /** Errores de cuentas de impuestos encontrados al generar impuestos; se pasan a los errores de contabilización. */
    private final LinkedHashSet<String> moTaxAccountErrors = new LinkedHashSet<>();

    /**
     * Ediciones manuales (en memoria) de los renglones generados (impuestos y contrapartidas),
     * por semana: clave de semana -> (clave de renglón generado -> renglón editado).
     * La edición manual siempre prevalece sobre el renglón recalculado.
     */
    private final Map<String, LinkedHashMap<String, SImportWeekMovProcurementFacility>> moGeneratedEdits = new HashMap<>();

    /**
     * Creates new form SDialogImportDocuments
     *
     * @param client GUI client.
     * @param formSubtype
     * @param title
     */
    public SDialogImportProcurementFacility(SGuiClient client, final int formSubtype, String title) {
        setFormSettings(client, SGuiConsts.BEAN_FORM_EDIT, SModConsts.CFGX_SWAP_IMP_AVO_WEEKS, formSubtype, title);
        initComponents();
        initComponentsCustom();
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        bgSearchBy = new javax.swing.ButtonGroup();
        bgDocMode = new javax.swing.ButtonGroup();
        jpDownload = new javax.swing.JPanel();
        jpDownloadW = new javax.swing.JPanel();
        jpDownloadW1 = new javax.swing.JPanel();
        jlUser = new javax.swing.JLabel();
        jtfUserName = new javax.swing.JTextField();
        jpDownloadW2 = new javax.swing.JPanel();
        jlPeriod = new javax.swing.JLabel();
        jcbMonths = new javax.swing.JComboBox<>();
        jpDownloadW3 = new javax.swing.JPanel();
        jlPeriod1 = new javax.swing.JLabel();
        moCalYear = new sa.lib.gui.bean.SBeanFieldCalendarYear();
        jpDownloadE = new javax.swing.JPanel();
        jpDownloadE1 = new javax.swing.JPanel();
        jbShowWeeks = new javax.swing.JButton();
        jbSelectAll = new javax.swing.JButton();
        jLabel11 = new javax.swing.JLabel();
        jbRecord = new javax.swing.JButton();
        jtfRecordSelected = new javax.swing.JTextField();
        jpDownloadE2 = new javax.swing.JPanel();
        jbClearWeeksProcurements = new javax.swing.JButton();
        jbUnselectAll = new javax.swing.JButton();
        jLabel21 = new javax.swing.JLabel();
        jbToAccount = new javax.swing.JButton();
        jbRejectWeek = new javax.swing.JButton();
        jpDownloadE3 = new javax.swing.JPanel();
        jLabel2b6 = new javax.swing.JLabel();
        jLabel32 = new javax.swing.JLabel();
        jbReverseAccounting = new javax.swing.JButton();
        jLabel2b5 = new javax.swing.JLabel();
        jpDownloadW4 = new javax.swing.JPanel();
        jckOnlyWithOutAccountFor = new javax.swing.JCheckBox();
        jpDocuments = new javax.swing.JPanel();
        jpDocumentsGrid = new javax.swing.JPanel();
        jpDocumentsGrid1 = new javax.swing.JPanel();
        jpDocumentsGrid11 = new javax.swing.JPanel();
        jpDocumentsGrid111 = new javax.swing.JPanel();
        jpDocumentsGrid112 = new javax.swing.JPanel();
        jpDocumentsGrid12 = new javax.swing.JPanel();
        jpDocumentsGrid121 = new javax.swing.JPanel();
        jlProgress = new javax.swing.JLabel();
        jpDocumentsGrid122 = new javax.swing.JPanel();
        jProgressBar = new javax.swing.JProgressBar();
        jpDocumentsProcessing = new javax.swing.JPanel();
        jpProcessingN = new javax.swing.JPanel();
        jpProcessingN13 = new javax.swing.JPanel();
        jbOpenProcurementFacility = new javax.swing.JButton();
        jpProcessingN1 = new javax.swing.JPanel();
        jlFolioRecord = new javax.swing.JLabel();
        jbOpenRecord1 = new javax.swing.JButton();
        jpProcessingN2 = new javax.swing.JPanel();
        jtfFolioRecord = new javax.swing.JTextField();
        jpProcessingN4 = new javax.swing.JPanel();
        jlReqPay = new javax.swing.JLabel();
        jpProcessingN5 = new javax.swing.JPanel();
        jtfRecordPeriod = new javax.swing.JTextField();
        jpProcessingN7 = new javax.swing.JPanel();
        jlReqPay1 = new javax.swing.JLabel();
        jpProcessingN8 = new javax.swing.JPanel();
        jtfRecordbranch = new javax.swing.JTextField();
        jpProcessingN10 = new javax.swing.JPanel();
        jlReqPay2 = new javax.swing.JLabel();
        jpProcessingN11 = new javax.swing.JPanel();
        jtfRecordCostCenter = new javax.swing.JTextField();
        jpProcessingN12 = new javax.swing.JPanel();
        jpProcessingN14 = new javax.swing.JPanel();
        jpProcessingN15 = new javax.swing.JPanel();
        jpProcessingN16 = new javax.swing.JPanel();
        jpProcessingN17 = new javax.swing.JPanel();
        jpProcessingN18 = new javax.swing.JPanel();
        jpProcessingN19 = new javax.swing.JPanel();
        jpProcessingN20 = new javax.swing.JPanel();

        setPreferredSize(new java.awt.Dimension(1024, 620));
        addWindowListener(new java.awt.event.WindowAdapter() {
            public void windowActivated(java.awt.event.WindowEvent evt) {
                formWindowActivated(evt);
            }
        });

        jpDownload.setBorder(javax.swing.BorderFactory.createTitledBorder("Semanas de bodegas"));
        jpDownload.setToolTipText("");
        jpDownload.setLayout(new java.awt.BorderLayout());

        jpDownloadW.setLayout(new java.awt.GridLayout(3, 1, 0, 1));

        jpDownloadW1.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jlUser.setText("Usuario:");
        jlUser.setPreferredSize(new java.awt.Dimension(75, 21));
        jpDownloadW1.add(jlUser);

        jtfUserName.setEditable(false);
        jtfUserName.setText("user.name");
        jtfUserName.setToolTipText("Usuario actual");
        jtfUserName.setFocusable(false);
        jtfUserName.setPreferredSize(new java.awt.Dimension(103, 21));
        jpDownloadW1.add(jtfUserName);

        jpDownloadW.add(jpDownloadW1);

        jpDownloadW2.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jlPeriod.setText("Mes:");
        jlPeriod.setPreferredSize(new java.awt.Dimension(75, 23));
        jpDownloadW2.add(jlPeriod);

        jcbMonths.setPreferredSize(new java.awt.Dimension(103, 21));
        jcbMonths.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jcbMonthsActionPerformed(evt);
            }
        });
        jpDownloadW2.add(jcbMonths);

        jpDownloadW.add(jpDownloadW2);

        jpDownloadW3.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jlPeriod1.setText("Año");
        jlPeriod1.setPreferredSize(new java.awt.Dimension(75, 23));
        jpDownloadW3.add(jlPeriod1);

        moCalYear.setDoubleBuffered(true);
        moCalYear.setPreferredSize(new java.awt.Dimension(103, 21));
        jpDownloadW3.add(moCalYear);

        jpDownloadW.add(jpDownloadW3);

        jpDownload.add(jpDownloadW, java.awt.BorderLayout.WEST);

        jpDownloadE.setLayout(new java.awt.GridLayout(3, 1, 0, 1));

        jpDownloadE1.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 5, 0));

        jbShowWeeks.setText("Mostrar semanas");
        jbShowWeeks.setMargin(new java.awt.Insets(2, 2, 2, 2));
        jbShowWeeks.setPreferredSize(new java.awt.Dimension(150, 23));
        jpDownloadE1.add(jbShowWeeks);

        jbSelectAll.setText("Seleccionar todas");
        jbSelectAll.setMargin(new java.awt.Insets(2, 2, 2, 2));
        jbSelectAll.setPreferredSize(new java.awt.Dimension(150, 23));
        jbSelectAll.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jbSelectAllActionPerformed(evt);
            }
        });
        jpDownloadE1.add(jbSelectAll);

        jLabel11.setPreferredSize(new java.awt.Dimension(5, 23));
        jpDownloadE1.add(jLabel11);

        jbRecord.setText("Seleccionar póliza");
        jbRecord.setMargin(new java.awt.Insets(2, 2, 2, 2));
        jbRecord.setPreferredSize(new java.awt.Dimension(150, 23));
        jpDownloadE1.add(jbRecord);

        jtfRecordSelected.setEditable(false);
        jtfRecordSelected.setToolTipText("");
        jtfRecordSelected.setFocusable(false);
        jtfRecordSelected.setMaximumSize(new java.awt.Dimension(150, 23));
        jtfRecordSelected.setMinimumSize(new java.awt.Dimension(150, 23));
        jtfRecordSelected.setPreferredSize(new java.awt.Dimension(150, 23));
        jtfRecordSelected.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jtfRecordSelectedActionPerformed(evt);
            }
        });
        jpDownloadE1.add(jtfRecordSelected);

        jpDownloadE.add(jpDownloadE1);

        jpDownloadE2.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 5, 0));

        jbClearWeeksProcurements.setText("Limpiar semanas");
        jbClearWeeksProcurements.setMargin(new java.awt.Insets(2, 2, 2, 2));
        jbClearWeeksProcurements.setPreferredSize(new java.awt.Dimension(150, 23));
        jpDownloadE2.add(jbClearWeeksProcurements);

        jbUnselectAll.setText("Deleccionar todas");
        jbUnselectAll.setMargin(new java.awt.Insets(2, 2, 2, 2));
        jbUnselectAll.setPreferredSize(new java.awt.Dimension(150, 23));
        jpDownloadE2.add(jbUnselectAll);

        jLabel21.setPreferredSize(new java.awt.Dimension(5, 23));
        jpDownloadE2.add(jLabel21);

        jbToAccount.setText("Contabilizar");
        jbToAccount.setMargin(new java.awt.Insets(2, 2, 2, 2));
        jbToAccount.setPreferredSize(new java.awt.Dimension(150, 23));
        jpDownloadE2.add(jbToAccount);

        jbRejectWeek.setText("Rechazar semana");
        jbRejectWeek.setMargin(new java.awt.Insets(2, 2, 2, 2));
        jbRejectWeek.setPreferredSize(new java.awt.Dimension(150, 23));
        jpDownloadE2.add(jbRejectWeek);

        jpDownloadE.add(jpDownloadE2);

        jpDownloadE3.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 5, 0));

        jLabel2b6.setPreferredSize(new java.awt.Dimension(150, 23));
        jpDownloadE3.add(jLabel2b6);

        jLabel32.setPreferredSize(new java.awt.Dimension(5, 23));
        jpDownloadE3.add(jLabel32);

        jbReverseAccounting.setText("Descontabilizar");
        jbReverseAccounting.setMargin(new java.awt.Insets(2, 2, 2, 2));
        jbReverseAccounting.setPreferredSize(new java.awt.Dimension(150, 23));
        jpDownloadE3.add(jbReverseAccounting);

        jLabel2b5.setPreferredSize(new java.awt.Dimension(150, 23));
        jpDownloadE3.add(jLabel2b5);

        jpDownloadE.add(jpDownloadE3);

        jpDownload.add(jpDownloadE, java.awt.BorderLayout.EAST);

        jpDownloadW4.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jckOnlyWithOutAccountFor.setText("Solo semanas sin contabilizar");
        jckOnlyWithOutAccountFor.setFocusable(false);
        jckOnlyWithOutAccountFor.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jckOnlyWithOutAccountForActionPerformed(evt);
            }
        });
        jpDownloadW4.add(jckOnlyWithOutAccountFor);

        jpDownload.add(jpDownloadW4, java.awt.BorderLayout.CENTER);

        getContentPane().add(jpDownload, java.awt.BorderLayout.NORTH);
        jpDownload.getAccessibleContext().setAccessibleName("");

        jpDocuments.setBorder(javax.swing.BorderFactory.createTitledBorder("Semanas de bodegas"));
        jpDocuments.setLayout(new java.awt.BorderLayout(5, 0));

        jpDocumentsGrid.setLayout(new java.awt.BorderLayout());

        jpDocumentsGrid1.setLayout(new java.awt.BorderLayout());

        jpDocumentsGrid11.setLayout(new java.awt.GridLayout(2, 1, 0, 2));

        jpDocumentsGrid111.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));
        jpDocumentsGrid11.add(jpDocumentsGrid111);

        jpDocumentsGrid112.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));
        jpDocumentsGrid11.add(jpDocumentsGrid112);

        jpDocumentsGrid1.add(jpDocumentsGrid11, java.awt.BorderLayout.CENTER);

        jpDocumentsGrid12.setLayout(new java.awt.GridLayout(2, 1, 0, 2));

        jpDocumentsGrid121.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jlProgress.setBackground(java.awt.SystemColor.controlHighlight);
        jlProgress.setText("Progreso...");
        jlProgress.setOpaque(true);
        jlProgress.setPreferredSize(new java.awt.Dimension(200, 20));
        jpDocumentsGrid121.add(jlProgress);

        jpDocumentsGrid12.add(jpDocumentsGrid121);

        jpDocumentsGrid122.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jProgressBar.setPreferredSize(new java.awt.Dimension(200, 20));
        jpDocumentsGrid122.add(jProgressBar);

        jpDocumentsGrid12.add(jpDocumentsGrid122);

        jpDocumentsGrid1.add(jpDocumentsGrid12, java.awt.BorderLayout.EAST);

        jpDocumentsGrid.add(jpDocumentsGrid1, java.awt.BorderLayout.SOUTH);

        jpDocuments.add(jpDocumentsGrid, java.awt.BorderLayout.CENTER);

        jpDocumentsProcessing.setLayout(new java.awt.BorderLayout());

        jpProcessingN.setLayout(new java.awt.GridLayout(20, 1, 0, 1));

        jpProcessingN13.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jbOpenProcurementFacility.setText("Ver semana");
        jbOpenProcurementFacility.setMargin(new java.awt.Insets(2, 2, 2, 2));
        jbOpenProcurementFacility.setPreferredSize(new java.awt.Dimension(150, 23));
        jpProcessingN13.add(jbOpenProcurementFacility);

        jpProcessingN.add(jpProcessingN13);

        jpProcessingN1.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jlFolioRecord.setText("Folio póliza:");
        jlFolioRecord.setPreferredSize(new java.awt.Dimension(125, 23));
        jpProcessingN1.add(jlFolioRecord);

        jbOpenRecord1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/erp/img/cal_cal.gif"))); // NOI18N
        jbOpenRecord1.setToolTipText("Mostrar póliza");
        jbOpenRecord1.setPreferredSize(new java.awt.Dimension(23, 23));
        jpProcessingN1.add(jbOpenRecord1);

        jpProcessingN.add(jpProcessingN1);

        jpProcessingN2.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jtfFolioRecord.setEditable(false);
        jtfFolioRecord.setText("ABC-000000");
        jtfFolioRecord.setToolTipText("");
        jtfFolioRecord.setFocusable(false);
        jtfFolioRecord.setPreferredSize(new java.awt.Dimension(150, 23));
        jpProcessingN2.add(jtfFolioRecord);

        jpProcessingN.add(jpProcessingN2);

        jpProcessingN4.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jlReqPay.setText("Período póliza:");
        jlReqPay.setPreferredSize(new java.awt.Dimension(150, 23));
        jpProcessingN4.add(jlReqPay);

        jpProcessingN.add(jpProcessingN4);

        jpProcessingN5.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jtfRecordPeriod.setEditable(false);
        jtfRecordPeriod.setText("ABC-000000");
        jtfRecordPeriod.setToolTipText("");
        jtfRecordPeriod.setFocusable(false);
        jtfRecordPeriod.setPreferredSize(new java.awt.Dimension(150, 23));
        jpProcessingN5.add(jtfRecordPeriod);

        jpProcessingN.add(jpProcessingN5);

        jpProcessingN7.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jlReqPay1.setText("Sucursal empresa:");
        jlReqPay1.setPreferredSize(new java.awt.Dimension(150, 23));
        jpProcessingN7.add(jlReqPay1);

        jpProcessingN.add(jpProcessingN7);

        jpProcessingN8.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jtfRecordbranch.setEditable(false);
        jtfRecordbranch.setText("ABC-000000");
        jtfRecordbranch.setToolTipText("");
        jtfRecordbranch.setFocusable(false);
        jtfRecordbranch.setPreferredSize(new java.awt.Dimension(150, 23));
        jpProcessingN8.add(jtfRecordbranch);

        jpProcessingN.add(jpProcessingN8);

        jpProcessingN10.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jlReqPay2.setText("Centro contable:");
        jlReqPay2.setPreferredSize(new java.awt.Dimension(150, 23));
        jpProcessingN10.add(jlReqPay2);

        jpProcessingN.add(jpProcessingN10);

        jpProcessingN11.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jtfRecordCostCenter.setEditable(false);
        jtfRecordCostCenter.setText("ABC-000000");
        jtfRecordCostCenter.setToolTipText("");
        jtfRecordCostCenter.setFocusable(false);
        jtfRecordCostCenter.setPreferredSize(new java.awt.Dimension(150, 23));
        jpProcessingN11.add(jtfRecordCostCenter);

        jpProcessingN.add(jpProcessingN11);

        jpProcessingN12.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));
        jpProcessingN.add(jpProcessingN12);

        jpProcessingN14.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));
        jpProcessingN.add(jpProcessingN14);

        jpProcessingN15.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));
        jpProcessingN.add(jpProcessingN15);

        jpProcessingN16.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));
        jpProcessingN.add(jpProcessingN16);

        jpProcessingN17.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));
        jpProcessingN.add(jpProcessingN17);

        jpProcessingN18.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));
        jpProcessingN.add(jpProcessingN18);

        jpProcessingN19.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));
        jpProcessingN.add(jpProcessingN19);

        jpProcessingN20.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));
        jpProcessingN.add(jpProcessingN20);

        jpDocumentsProcessing.add(jpProcessingN, java.awt.BorderLayout.NORTH);

        jpDocuments.add(jpDocumentsProcessing, java.awt.BorderLayout.EAST);

        getContentPane().add(jpDocuments, java.awt.BorderLayout.CENTER);
        jpDocuments.getAccessibleContext().setAccessibleDescription("");
    }// </editor-fold>//GEN-END:initComponents

    private void formWindowActivated(java.awt.event.WindowEvent evt) {//GEN-FIRST:event_formWindowActivated
        windowActivated();
    }//GEN-LAST:event_formWindowActivated

    private void jcbMonthsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jcbMonthsActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_jcbMonthsActionPerformed

    private void jckOnlyWithOutAccountForActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jckOnlyWithOutAccountForActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_jckOnlyWithOutAccountForActionPerformed

    private void jtfRecordSelectedActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jtfRecordSelectedActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_jtfRecordSelectedActionPerformed

    private void jbSelectAllActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jbSelectAllActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_jbSelectAllActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.ButtonGroup bgDocMode;
    private javax.swing.ButtonGroup bgSearchBy;
    private javax.swing.JLabel jLabel11;
    private javax.swing.JLabel jLabel21;
    private javax.swing.JLabel jLabel2b5;
    private javax.swing.JLabel jLabel2b6;
    private javax.swing.JLabel jLabel32;
    private javax.swing.JProgressBar jProgressBar;
    private javax.swing.JButton jbClearWeeksProcurements;
    private javax.swing.JButton jbOpenProcurementFacility;
    private javax.swing.JButton jbOpenRecord1;
    private javax.swing.JButton jbRecord;
    private javax.swing.JButton jbRejectWeek;
    private javax.swing.JButton jbReverseAccounting;
    private javax.swing.JButton jbSelectAll;
    private javax.swing.JButton jbShowWeeks;
    private javax.swing.JButton jbToAccount;
    private javax.swing.JButton jbUnselectAll;
    private javax.swing.JComboBox<String> jcbMonths;
    private javax.swing.JCheckBox jckOnlyWithOutAccountFor;
    private javax.swing.JLabel jlFolioRecord;
    private javax.swing.JLabel jlPeriod;
    private javax.swing.JLabel jlPeriod1;
    private javax.swing.JLabel jlProgress;
    private javax.swing.JLabel jlReqPay;
    private javax.swing.JLabel jlReqPay1;
    private javax.swing.JLabel jlReqPay2;
    private javax.swing.JLabel jlUser;
    private javax.swing.JPanel jpDocuments;
    private javax.swing.JPanel jpDocumentsGrid;
    private javax.swing.JPanel jpDocumentsGrid1;
    private javax.swing.JPanel jpDocumentsGrid11;
    private javax.swing.JPanel jpDocumentsGrid111;
    private javax.swing.JPanel jpDocumentsGrid112;
    private javax.swing.JPanel jpDocumentsGrid12;
    private javax.swing.JPanel jpDocumentsGrid121;
    private javax.swing.JPanel jpDocumentsGrid122;
    private javax.swing.JPanel jpDocumentsProcessing;
    private javax.swing.JPanel jpDownload;
    private javax.swing.JPanel jpDownloadE;
    private javax.swing.JPanel jpDownloadE1;
    private javax.swing.JPanel jpDownloadE2;
    private javax.swing.JPanel jpDownloadE3;
    private javax.swing.JPanel jpDownloadW;
    private javax.swing.JPanel jpDownloadW1;
    private javax.swing.JPanel jpDownloadW2;
    private javax.swing.JPanel jpDownloadW3;
    private javax.swing.JPanel jpDownloadW4;
    private javax.swing.JPanel jpProcessingN;
    private javax.swing.JPanel jpProcessingN1;
    private javax.swing.JPanel jpProcessingN10;
    private javax.swing.JPanel jpProcessingN11;
    private javax.swing.JPanel jpProcessingN12;
    private javax.swing.JPanel jpProcessingN13;
    private javax.swing.JPanel jpProcessingN14;
    private javax.swing.JPanel jpProcessingN15;
    private javax.swing.JPanel jpProcessingN16;
    private javax.swing.JPanel jpProcessingN17;
    private javax.swing.JPanel jpProcessingN18;
    private javax.swing.JPanel jpProcessingN19;
    private javax.swing.JPanel jpProcessingN2;
    private javax.swing.JPanel jpProcessingN20;
    private javax.swing.JPanel jpProcessingN4;
    private javax.swing.JPanel jpProcessingN5;
    private javax.swing.JPanel jpProcessingN7;
    private javax.swing.JPanel jpProcessingN8;
    private javax.swing.JTextField jtfFolioRecord;
    private javax.swing.JTextField jtfRecordCostCenter;
    private javax.swing.JTextField jtfRecordPeriod;
    private javax.swing.JTextField jtfRecordSelected;
    private javax.swing.JTextField jtfRecordbranch;
    private javax.swing.JTextField jtfUserName;
    private sa.lib.gui.bean.SBeanFieldCalendarYear moCalYear;
    // End of variables declaration//GEN-END:variables

    /*
     * Private methods.
     */
    @SuppressWarnings("unchecked")
    private void initComponentsCustom() {
        SGuiUtils.setWindowBounds(this, 1024, 670);

        String[] months = SLibTimeUtils.createMonthsOfYear(Locale.getDefault(), Calendar.LONG);
        for (String month : months) {
            jcbMonths.addItem(month);
        }
        
        jcbMonths.setSelectedIndex(SLibTimeUtils.digestMonth(miClient.getSession().getCurrentDate())[1] - 1);
        moCalYear.setValue(SLibTimeUtils.digestYear(miClient.getSession().getCurrentDate())[0]);

        moDialogRecordPicker = new SDialogRecordPicker((SClientInterface) miClient, SDataConstants.FINX_REC_USER);
        
        moFields.setFormButton(jbShowWeeks);

        jbSave.setEnabled(false);
        jbCancel.setText(SGuiConsts.TXT_BTN_CLOSE);
        jbCancel.setPreferredSize(new Dimension(75, 23));

        msCompanyName = SDataReadDescriptions.getCatalogueDescription((SClientInterface) miClient, SDataConstants.CFGU_CO, new int[]{miClient.getSession().getConfigCompany().getCompanyId()}, SLibConstants.DESCRIPTION_NAME);
        
        moImportationsGrid = new SGridPaneForm(miClient, SModConsts.CFGX_SWAP_PROCUREMENT_WEEKS, 1, "Bodegas", null) {
            @Override
            public void actionMouseClicked() {
                actionOpenSelectedProcurementFacility();
            }
            
            @Override
            public void initGrid() {
                setRowButtonsEnabled(false);
            }

            @Override
            public ArrayList<SGridColumnForm> createGridColumns() {
                SGridColumnForm column;
                ArrayList<SGridColumnForm> gridColumnsForm = new ArrayList<>();

                gridColumnsForm.add(new SGridColumnForm(SGridConsts.COL_TYPE_INT_1B, "Semana #", 60));  // col 0
                gridColumnsForm.add(new SGridColumnForm(SGridConsts.COL_TYPE_DATE, "Fecha inicio"));
                gridColumnsForm.add(new SGridColumnForm(SGridConsts.COL_TYPE_DATE, "Fecha fin"));
                gridColumnsForm.add(new SGridColumnForm(SGridConsts.COL_TYPE_TEXT, "Bodega"));
                gridColumnsForm.add(new SGridColumnForm(SGridConsts.COL_TYPE_TEXT, "Estatus"));
                gridColumnsForm.add(new SGridColumnForm(SGridConsts.COL_TYPE_TEXT, "Tipo movimiento"));
                gridColumnsForm.add(new SGridColumnForm(SGridConsts.COL_TYPE_TEXT, "Movimientos"));
                column = new SGridColumnForm(SGridConsts.COL_TYPE_BOOL_S, "Contabilizado", 90);
                column.setEditable(false);
                gridColumnsForm.add(column);
                column = new SGridColumnForm(SGridConsts.COL_TYPE_BOOL_S, "Seleccionar", 70);
                column.setEditable(true);
                gridColumnsForm.add(column);
                gridColumnsForm.add(new SGridColumnForm(SGridConsts.COL_TYPE_TEXT, "Período póliza"));
                gridColumnsForm.add(new SGridColumnForm(SGridConsts.COL_TYPE_TEXT, "Sucursal empresa"));
                gridColumnsForm.add(new SGridColumnForm(SGridConsts.COL_TYPE_TEXT, "Centro contable"));
                gridColumnsForm.add(new SGridColumnForm(SGridConsts.COL_TYPE_TEXT, "Folio póliza"));
                
                return gridColumnsForm;
            }
        };

        moImportationsGrid.setForm(null);
        moImportationsGrid.setPaneFormOwner(null);
        jpDocumentsGrid.add(moImportationsGrid, BorderLayout.CENTER);

        jlStatus = new JLabel();
        jpCommandLeft.add(jlStatus);
        clearProgress();

        ((FlowLayout) jpCommandCenter.getLayout()).setAlignment(FlowLayout.RIGHT);

        mbAllowLinkGreaterInvoices = miClient.getSession().getUser().hasPrivilege(SDataConstantsSys.PRV_PUR_LINK_INV_GREATER);

        jtfUserName.setText(miClient.getSession().getUser().getName());
        jtfUserName.setCaretPosition(0);

        try {
            maImportedDocuments = new ArrayList<>();
            maImportedAccountingaccount = new ArrayList<>();
            maImportedCostCenter = new ArrayList<>();
            maImportedItems = new ArrayList<>();
            maWeekMovProcurementFacility = new ArrayList<>();

            ObjectMapper mapper = new ObjectMapper();
            JsonNode config = mapper.readTree(SCfgUtils.getParamValue(miClient.getSession().getStatement(), SDataConstantsSys.CFG_PARAM_SWAP_SERVICES_AVO_CONFIG));

            msSyncUrlGetProcurementFacilities = "";

            // Recuperar la configuración base de las URLS:
            String syncHost;
            syncHost = SAuthJsonUtils.getValueOfElementAsText(config, SSwapConsts.CFG_OBJ_AVO_SRV, SSwapConsts.CFG_ATT_URL);

            msSyncUrlGetProcurementFacilities = syncHost + SAuthJsonUtils.getValueOfElementAsText(config, SSwapConsts.CFG_OBJ_AVO_SRV_SEASON_EXPORT, SSwapConsts.CFG_ATT_URL);
            msSyncUrlGetLAccountingAccount = syncHost + SAuthJsonUtils.getValueOfElementAsText(config, SSwapConsts.CFG_OBJ_AVO_SRV_ACCOUNTING_ACCOUNTS, SSwapConsts.CFG_ATT_URL);
            msSyncUrlGetLCostCenter = syncHost + SAuthJsonUtils.getValueOfElementAsText(config, SSwapConsts.CFG_OBJ_AVO_SRV_COST_CENTERS, SSwapConsts.CFG_ATT_URL);
            msSyncUrlGetLItems = syncHost + SAuthJsonUtils.getValueOfElementAsText(config, SSwapConsts.CFG_OBJ_AVO_SRV_ITEMS, SSwapConsts.CFG_ATT_URL);
            msSyncUrlGetMovements = syncHost + SAuthJsonUtils.getValueOfElementAsText(config, SSwapConsts.CFG_OBJ_AVO_SRV_BATCH_MOVEMENTS, SSwapConsts.CFG_ATT_URL);
            msSyncUrlPostToggleAccounting = syncHost + SAuthJsonUtils.getValueOfElementAsText(config, SSwapConsts.CFG_OBJ_AVO_SRV_TOGGLE_ACCOUNTING, SSwapConsts.CFG_ATT_URL);
            
            moTaxCatalog = new SWeekTaxCatalog(miClient.getSession().getStatement());

            // Las cuentas contables de los impuestos se obtienen en generateTax con SFinAccountUtilities.obtainTaxAccountId
        }
        catch (Exception e) {
            e.printStackTrace();
            SLibUtils.showException(this, e);
        }
    }

    /**
     * Asigna a un renglón de impuesto su cuenta contable y su cuenta de mayor, obtenidas con
     * SFinAccountUtilities.obtainTaxAccountId (categoría de documento: compras; tipo de contabilización: pagado).
     * Si no se puede obtener, el renglón conserva su cuenta y el error se agrega a moTaxAccountErrors.
     * @param mov Renglón de impuesto.
     * @param taxKey Clave del impuesto ([impuesto básico, impuesto]).
     * @param taxName Nombre del impuesto, para los mensajes de error.
     */
    private void setTaxAccount(final SImportWeekMovProcurementFacility mov, final int[] taxKey, final String taxName) {
        SDataAccount[] accounts = obtainTaxAccount(taxKey, getTaxAccountDate(mov), taxName);

        if (accounts != null) {
            mov.setDataAccount(accounts[0]);
            mov.setDataAccountMajor(accounts[1]); // la cuenta de mayor define el tipo de movimiento de sistema (impuesto)
        }
    }

    /**
     * Fecha con la que se busca la configuración de la cuenta del impuesto: fin de la semana del movimiento o, si no la tiene, la fecha de la sesión.
     * @param mov
     * @return
     */
    private Date getTaxAccountDate(final SImportWeekMovProcurementFacility mov) {
        if (mov.oProcurementFacility != null && mov.oProcurementFacility.EndDate != null) {
            return mov.oProcurementFacility.EndDate;
        }

        return miClient.getSession().getCurrentDate();
    }

    /**
     * Obtiene la cuenta contable de un impuesto y su cuenta de mayor.
     * @param taxKey Clave del impuesto ([impuesto básico, impuesto]).
     * @param date Fecha de vigencia de la configuración.
     * @param taxName Nombre del impuesto, para los mensajes de error.
     * @return Arreglo [cuenta, cuenta de mayor], o null si no se pudo obtener (el error se agrega a moTaxAccountErrors).
     */
    private SDataAccount[] obtainTaxAccount(final int[] taxKey, final Date date, final String taxName) {
        if (taxKey == null || taxKey.length < 2) {
            moTaxAccountErrors.add("- " + taxName + ": el movimiento no tiene clave de impuesto.\n");
            return null;
        }

        String key = taxKey[0] + "_" + taxKey[1] + "_" + SLibUtils.DbmsDateFormatDate.format(date);

        if (moTaxAccounts.containsKey(key)) {
            return moTaxAccounts.get(key);
        }

        if (moTaxAccountFailures.containsKey(key)) {
            moTaxAccountErrors.add(moTaxAccountFailures.get(key));
            return null;
        }

        String error = null;
        SDataAccount[] accounts = null;

        try {
            Statement statement = miClient.getSession().getStatement();
            String accountId = SFinAccountUtilities.obtainTaxAccountId(taxKey, SDataConstantsSys.TRNS_CT_DPS_PUR, date, SDataConstantsSys.FINX_ACC_PAY, statement);

            SDataAccount account = new SDataAccount();
            SDataAccount ledger = new SDataAccount();

            if (accountId == null || accountId.isEmpty()) {
                error = "no tiene cuenta contable configurada";
            }
            else if (account.read(new String[] { accountId }, statement) != SLibConstants.DB_ACTION_READ_OK) {
                error = "no existe la cuenta contable " + accountId;
            }
            else if (ledger.read(new String[] { account.getDbmsPkLedgerAccountIdXXX() }, statement) != SLibConstants.DB_ACTION_READ_OK) {
                error = "no existe la cuenta de mayor de la cuenta contable " + accountId;
            }
            else {
                accounts = new SDataAccount[] { account, ledger };
            }
        }
        catch (Exception e) {
            Logger.getLogger(SDialogImportProcurementFacility.class.getName()).log(Level.SEVERE, null, e);
            error = e.getMessage();
        }

        if (accounts != null) {
            moTaxAccounts.put(key, accounts);
        }
        else {
            String message = "- Cuenta contable de " + taxName + " (impuesto [" + taxKey[0] + ", " + taxKey[1] + "]): " + error + ".\n";
            moTaxAccountFailures.put(key, message);
            moTaxAccountErrors.add(message);
        }

        return accounts;
    }

    private void handleShowException(final Exception e) {
        System.err.println(e);
        e.printStackTrace();

        // Puede llamarse desde un SwingWorker: la interfaz solo se toca en el hilo de Swing
        runOnEdt(() -> {
            SLibUtils.showException(this, e);

            actionPerformedClearWeeks();
            jbShowWeeks.requestFocusInWindow();
        });
    }

    /**
     * Ejecuta la tarea en el hilo de Swing (EDT) y espera a que termine.
     * Los métodos process* se ejecutan en un SwingWorker y no deben modificar la tabla fuera del EDT.
     * @param task
     */
    private void runOnEdt(final Runnable task) {
        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        }
        else {
            try {
                SwingUtilities.invokeAndWait(task);
            }
            catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            catch (java.lang.reflect.InvocationTargetException e) {
                throw new RuntimeException(e.getCause() != null ? e.getCause() : e);
            }
        }
    }

    /**
     * Renglón seleccionado de la tabla de semanas, o null si no hay selección válida.
     * Valida el índice contra los renglones del modelo: al limpiar o repoblar la tabla, la selección puede quedar
     * apuntando a un renglón que ya no existe (IndexOutOfBoundsException: Index: 0, Size: 0).
     * @return
     */
    private SImportProcurementFacility getSelectedProcurementFacility() {
        int viewRow = moImportationsGrid.getTable().getSelectedRow();

        if (viewRow < 0 || viewRow >= moImportationsGrid.getTable().getRowCount()) {
            return null;
        }

        int modelRow = moImportationsGrid.getTable().convertRowIndexToModel(viewRow);

        if (modelRow < 0 || modelRow >= moImportationsGrid.getModel().getGridRows().size()) {
            return null;
        }

        return (SImportProcurementFacility) moImportationsGrid.getModel().getGridRows().get(modelRow);
    }

    private void disableFieldsOfSearchBy() {
        jbShowWeeks.setEnabled(false);
    }

    private void enableFieldsForShowingProcurementFacilities(final boolean setShowingProcurementFacilitiesModeOn) {
        jbShowWeeks.setEnabled(!setShowingProcurementFacilitiesModeOn);
        jbClearWeeksProcurements.setEnabled(setShowingProcurementFacilitiesModeOn);
        jbOpenProcurementFacility.setEnabled(setShowingProcurementFacilitiesModeOn);
        jbRecord.setEnabled(setShowingProcurementFacilitiesModeOn);
        jbSelectAll.setEnabled(setShowingProcurementFacilitiesModeOn);
        jbUnselectAll.setEnabled(setShowingProcurementFacilitiesModeOn);
        jbReverseAccounting.setEnabled(setShowingProcurementFacilitiesModeOn);
        jbRejectWeek.setEnabled(false);
    }
    
    private void initProgress() {
        jlProgress.setText("Preparando la petición...");
        jProgressBar.setValue(0);
        jProgressBar.setStringPainted(false);
        jProgressBar.setIndeterminate(true);
    }

    private void startProgress() {
        jProgressBar.setValue(0);
        jProgressBar.setStringPainted(true);
        jProgressBar.setIndeterminate(false);
    }

    private void clearProgress() {
        jlProgress.setText("");
        jProgressBar.setValue(0);
        jProgressBar.setStringPainted(false);
        jProgressBar.setIndeterminate(false);
    }

    /**
     * Metodo para obtener y procesar la lista de las bodegas por semana,
     * regresa un array que se puede consultar en la ruta api/season-export/ de apiDog
     *
     * @param connectio
     * @param callback
     * @param percentaje
     * @param initPercentaje
     */
    private void processShowProcurementFacilities(final HttpURLConnection connection, final SProgressCallback callback, int percentaje, int initPercentaje) throws Exception {
        int countRetreived = 0;
        Exception exception = null;
        int countProcurement = 0;
        Statement statement = miClient.getSession().getStatement();

        try {
            try (InputStream is = connection.getInputStream()) {
                ObjectMapper mapper = new ObjectMapper();
                JsonNode root = mapper.readTree(is);
                JsonNode weeks = root.path("weeks");

                if (weeks.isArray()) {
                    runOnEdt(() -> actionPerformedClearWeeks());
                    startProgress();
                    for (JsonNode docNode : weeks) {
                        callback.onProgress((int) ((++countRetreived / (double) root.size()) * percentaje));
                        JsonNode lProcurements = docNode.path("procurement_facilities");
                        for (JsonNode oProcurement : lProcurements) {
                            JsonNode accountingTypes = oProcurement.path("accounting_types");
                            for (JsonNode accountingType : accountingTypes) {
                                SImportProcurementFacility oProcurementFacilityWeek = new SImportProcurementFacility(
                                    root.get("season_year").asInt(),
                                    root.get("month_number").asInt(),
                                    docNode.get("week_month_number").asInt(),
                                    docNode.get("start_date").asText(),
                                    docNode.get("end_date").asText(),
                                    oProcurement,
                                    miClient.getSession().getStatement(),
                                    accountingType
                                );
                                
                                SDataFacilityRec oFacilityRec = new SDataFacilityRec();

                                if(oFacilityRec.findByExtDataId(oProcurementFacilityWeek.FacilitySeasonWeekId, oProcurementFacilityWeek.accountingTypeId, statement) == SLibConstants.DB_ACTION_READ_OK){
                                    oProcurementFacilityWeek.setIsAccountedFor(true);
                                }

                                if (jckOnlyWithOutAccountFor.isSelected() && !oProcurementFacilityWeek.isAccountedFor) {
                                    ++countProcurement;
                                    maImportedDocuments.add(oProcurementFacilityWeek);
                                }

                                if (!jckOnlyWithOutAccountFor.isSelected()) {
                                    ++countProcurement;
                                    maImportedDocuments.add(oProcurementFacilityWeek);
                                }
                            }
                        }
                    }
                }

                callback.onProgress(initPercentaje + percentaje);

                final int weeksRetreived = countRetreived;
                final int rowsRetreived = countProcurement;

                // La tabla y los mensajes se actualizan en el hilo de Swing
                runOnEdt(() -> {
                    enableFieldsForShowingProcurementFacilities(true);

                    String message = "Resumen de la búsqueda de semanas por bodega para " + jcbMonths.getSelectedItem().toString() + ":\n\n"
                            + "Semanas de " + jcbMonths.getSelectedItem().toString() + " por bodega: " + weeksRetreived + "\n\n"
                            + "Renglones totales: " + rowsRetreived;

                    if (weeksRetreived == 0) {
                        message = "No se encontraron semanas por bodega para " + jcbMonths.getSelectedItem().toString();
                    }

                    if (showMessageGetWeeks) {
                        miClient.showMsgBoxInformation(message);
                    }

                    itemStateChangedDocType(true);
                });
            }
        }
        catch (Exception e) {
            exception = e;
            handleShowException(e);
        }
        finally {
            mbDocumentsBeingUpdated = false;
            if (exception != null) {
                throw exception;
            }
        }
    }
    
    /**
     * Metodo para obtener y procesar la lista de las cuentas contables que se encuentran en el portal de AME,
     * regresa un array que se puede consultar en la ruta api/accounting-accounts/ de apiDog
     *
     * @param connectio
     * @param callback
     * @param percentaje
     * @param initPercentaje
     */
    private void processLAccountingAccount(final HttpURLConnection connection, final SProgressCallback callback, int percentaje, int initPercentaje) throws Exception {
        int countRetreived = initPercentaje;
        Exception exception = null;

        try {
            try (InputStream is = connection.getInputStream()) {
                ObjectMapper mapper = new ObjectMapper();
                JsonNode root = mapper.readTree(is);

                if (root.isArray()) {
                    startProgress();

                    for (JsonNode docNode : root) {
                        callback.onProgress((int) ((++countRetreived / (double) root.size()) * percentaje));
                        SImportAccountingAccount oAccountingAccount = new SImportAccountingAccount(docNode);
                        maImportedAccountingaccount.add(oAccountingAccount);
                    }
                }

                callback.onProgress(initPercentaje + percentaje);
            }
        }
        catch (Exception e) {
            exception = e;
            handleShowException(e);
        }
        finally {
            if (exception != null) {
                throw exception;
            }
        }
    }
    
    /**
     * Metodo para obtener y procesar la lista de los centros de costo que se encuentran en el portal de AME,
     * regresa un array que se puede consultar en la ruta api/cost-centers/ de apiDog
     *
     * @param connectio
     * @param callback
     * @param percentaje
     * @param initPercentaje
     */
    private void processLCostCenter(final HttpURLConnection connection, final SProgressCallback callback, int percentaje, int initPercentaje) throws Exception {
        int countRetreived = initPercentaje;
        Exception exception = null;

        try {
            try (InputStream is = connection.getInputStream()) {
                ObjectMapper mapper = new ObjectMapper();
                JsonNode root = mapper.readTree(is);

                if (root.isArray()) {
                    startProgress();

                    for (JsonNode docNode : root) {
                        callback.onProgress((int) ((++countRetreived / (double) root.size()) * percentaje));
                        SImportCostCenter oCostCenter = new SImportCostCenter(docNode);
                        maImportedCostCenter.add(oCostCenter);
                    }
                }

                callback.onProgress(initPercentaje + percentaje);
            }
        }
        catch (Exception e) {
            exception = e;
            handleShowException(e);
        }
        finally {
            if (exception != null) {
                throw exception;
            }
        }
    }
    
    /**
     * Metodo para obtener y procesar la lista de items contables que se encuentran en el portal de AME,
     * regresa un array que se puede consultar en la ruta /api/items/ de apiDog
     *
     * @param connectio
     * @param callback
     * @param percentaje
     * @param initPercentaje
     */
    private void processLItems(final HttpURLConnection connection, final SProgressCallback callback, int percentaje, int initPercentaje) throws Exception {
        int countRetreived = initPercentaje;
        Exception exception = null;

        try {
            try (InputStream is = connection.getInputStream()) {
                ObjectMapper mapper = new ObjectMapper();
                JsonNode root = mapper.readTree(is);

                if (root.isArray()) {
                    startProgress();

                    for (JsonNode docNode : root) {
                        callback.onProgress((int) ((++countRetreived / (double) root.size()) * percentaje));
                        SImportItems oItem = new SImportItems(docNode);
                        maImportedItems.add(oItem);
                    }
                }

                callback.onProgress(initPercentaje + percentaje);
            }
        }
        catch (Exception e) {
            exception = e;
            handleShowException(e);
        }
        finally {
            if (exception != null) {
                throw exception;
            }
        }
    }
    
    public boolean validateFields(){
        boolean valid = true;
        if (jcbMonths.getSelectedItem().equals("")) {
            valid = false;
            miClient.showMsgBoxWarning("Se debe seleccionar mes");
        }
        if (moCalYear.getValue() <= 0){
            valid = false;
            miClient.showMsgBoxWarning("Se debe seleccionar un año");
        }
        return valid;
    }
    
    /**
     * Método genérico para crear conexiones
     *
     * @param urlString
     * @param method
     */
    private HttpURLConnection createConnection(String urlString, String method) throws Exception {
        URL url = new URL(urlString);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();

        connection.setConnectTimeout(SSwapConsts.TIME_30_SEC);
        connection.setReadTimeout(SSwapConsts.TIME_30_SEC);
        connection.setRequestMethod(method);

        // Configurar headers comunes
        String charset = java.nio.charset.StandardCharsets.UTF_8.name();
        connection.setRequestProperty("Accept-Charset", charset);
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setRequestProperty("Accept", "application/json");

        // Agregar token si existe
        if (sAmeToken != null && !sAmeToken.isEmpty()) {
            String cleanToken = sAmeToken.trim().replaceAll("^\"|\"$", "");
            connection.setRequestProperty("Authorization", "Bearer " + cleanToken);
        }

        connection.setDoInput(true);

        return connection;
    }

    /**
     * Metodo principal para obtener las cuentas contables, centros de costo, items y las bodegas por semana
     */
    private void actionShowWeeks() {
        boolean validation;
        validation = validateFields();

        if (validation) {
            try {
                mbDocumentsBeingUpdated = true;

                disableFieldsOfSearchBy();
                
                String urlQueryGetProcurementFacilities;
                urlQueryGetProcurementFacilities = msSyncUrlGetProcurementFacilities;
                urlQueryGetProcurementFacilities = urlQueryGetProcurementFacilities.replace("<season_year>", moCalYear.getValue().toString());
                urlQueryGetProcurementFacilities = urlQueryGetProcurementFacilities.replace("<month_number>", "" + jcbMonths.getSelectedIndex());
                urlQueryGetProcurementFacilities = urlQueryGetProcurementFacilities.replace("<only_accountable>", "" + true);
                urlQueryGetProcurementFacilities = urlQueryGetProcurementFacilities.replace("<group_by_accounting_type>", "" + true);
                urlQueryGetProcurementFacilities = urlQueryGetProcurementFacilities.replace("<company_id>", "" + miClient.getSession().getConfigCompany().getCompanyId());
                
                HttpURLConnection connectionGetProcurementFacilities = createConnection(urlQueryGetProcurementFacilities, SHttpConsts.METHOD_GET);
                
                String urlQueryGetLAccountingAccount;
                urlQueryGetLAccountingAccount = msSyncUrlGetLAccountingAccount;
                urlQueryGetLAccountingAccount = urlQueryGetLAccountingAccount.replace("<company_erp_id>", "" + miClient.getSession().getConfigCompany().getCompanyId());
                
                HttpURLConnection connectionGetLAccountingAccount = createConnection(urlQueryGetLAccountingAccount, SHttpConsts.METHOD_GET);
                
                String urlQueryGetLCostCenter;
                urlQueryGetLCostCenter = msSyncUrlGetLCostCenter;
                urlQueryGetLCostCenter = urlQueryGetLCostCenter.replace("<company_erp_id>", "" + miClient.getSession().getConfigCompany().getCompanyId());
                
                HttpURLConnection connectionGetLCostCenter = createConnection(urlQueryGetLCostCenter, SHttpConsts.METHOD_GET);
                
                String urlQueryGetLItems;
                urlQueryGetLItems = msSyncUrlGetLItems;
                urlQueryGetLItems = urlQueryGetLItems.replace("<company_erp_id>", "" + miClient.getSession().getConfigCompany().getCompanyId());
                
                HttpURLConnection connectionGetLItems = createConnection(urlQueryGetLItems, SHttpConsts.METHOD_GET);

                initProgress();

                SwingWorker<Void, Integer> worker = new SwingWorker<Void, Integer>() {

                    @Override
                    protected Void doInBackground() throws Exception {
                        processLAccountingAccount(connectionGetLAccountingAccount, progress -> {
                            publish(progress);
                        }, 25, 0);
                        
                        processLCostCenter(connectionGetLCostCenter, progress -> {
                            publish(progress);
                        }, 25, 25);
                        
                        processLItems(connectionGetLItems, progress -> {
                            publish(progress);
                        }, 25, 50);
                        
                        processShowProcurementFacilities(connectionGetProcurementFacilities, progress -> {
                            publish(progress);
                        }, 25, 75);
                        return null;
                    }

                    @Override
                    protected void process(List<Integer> chunks) {
                        int latest = chunks.get(chunks.size() - 1);
                        jProgressBar.setValue(latest);
                    }

                    @Override
                    protected void done() {
                        clearProgress();
                    }
                };

                worker.execute();
            }
            catch (Exception e) {
                handleShowException(e);
            }
        }
    }

    /**
     * Metodo para limpiar la tabla de las semanas de bodegas
     */
    private void actionPerformedClearWeeks() {
        try {
            mbDocumentsBeingUpdated = true; // prevents item-state-change events from being handled!

            maImportedDocuments.clear();
            moImportationsGrid.populateGrid(new Vector<>());
            moImportationsGrid.getTable().setRowSorter(null);
            moImportationsGrid.getTable().getTableHeader().setReorderingAllowed(false);
            renderCurrentRecord();

            enableFieldsForShowingProcurementFacilities(false);

            jlStatus.setText("");
            clearProgress();
        }
        catch (Exception e) {
            System.err.println(e);
            e.printStackTrace();
            SLibUtils.showException(this, e);
        }
        finally {
            mbDocumentsBeingUpdated = false; // enables item state change events from being handled again!
        }
    }

    /**
     * Metodo para abrir una semana de una bodega y ver sus movimientos
     */
    private void actionOpenSelectedProcurementFacility() {
        SImportProcurementFacility row = getSelectedProcurementFacility();

        if (row == null) {
            miClient.showMsgBoxWarning(SGridConsts.MSG_SELECT_ROW);
            return;
        }

        if (row.isAccountedFor) {
            miClient.showMsgBoxWarning("La semana ya fue contabilizada, no se puede editar.");
            return;
        }
        
        String title = "Importacion de gastos";
        moDialogImportWeekProcurementFacility = new SDialogImportWeekProcurementFacility(
                (SGuiClient) miClient,
                SSwapConsts.TXN_DOC_TYPE_AVO_WEEKS_MOVEMENTS,
                title, sAmeToken,
                this,
                row,
                maImportedAccountingaccount,
                maImportedCostCenter,
                maImportedItems
        );
        
        moDialogImportWeekProcurementFacility.resetForm();
        moDialogImportWeekProcurementFacility.actionShowWeek();
        moDialogImportWeekProcurementFacility.setVisible(true);
    }
    
    /**
     * Metodo para mostrar la póliza seleccionada
     */
    private void renderCurrentRecord() {
        SImportProcurementFacility oProcurement = getSelectedProcurementFacility();

        if (oProcurement == null) {
            jtfFolioRecord.setText("");
            jtfRecordPeriod.setText("");
            jtfRecordbranch.setText("");
            jtfRecordCostCenter.setText("");
            jbOpenRecord1.setEnabled(false);
        }
        else {
            if (oProcurement.moRecord != null) {
                if (oProcurement.moRecord.getPkNumberId() != 0) {
                    jtfFolioRecord.setText(oProcurement.moRecord.getRecordNumber());
                    jtfRecordPeriod.setText(oProcurement.moRecord.getRecordPeriod());
                    jtfRecordbranch.setText(oProcurement.moRecord.getDbmsCompanyBranchCode());
                    jtfRecordCostCenter.setText(oProcurement.moRecord.getDbmsBookkeepingCenterCode());
                    jbOpenRecord1.setEnabled(true);
                } else {
                    jtfFolioRecord.setText("");
                    jtfRecordPeriod.setText("");
                    jtfRecordbranch.setText("");
                    jtfRecordCostCenter.setText("");
                    jbOpenRecord1.setEnabled(false);
                }
            }
        }
    }

    private void populateProcurementFacilityGrid(final ArrayList<SImportProcurementFacility> procurementFacility,
            final boolean focusProcurementFacilityGridTable) {
        moImportationsGrid.populateGrid(new Vector<>(procurementFacility), this);
        moImportationsGrid.getTable().setRowSorter(null);
        moImportationsGrid.getTable().setDragEnabled(false);
        moImportationsGrid.getTable().getTableHeader().setReorderingAllowed(false);
        moImportationsGrid.getTable().setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        moImportationsGrid.setSelectedGridRow(0);

        if (focusProcurementFacilityGridTable) {
            moImportationsGrid.getTable().requestFocusInWindow();
        }

        jlStatus.setText("Semanas por bodega elegibles: "
                + SLibUtils.DecimalFormatInteger.format(maImportedDocuments.size())
                + "; mostrados: "
                + SLibUtils.DecimalFormatInteger.format(procurementFacility.size()));
    }

    private void itemStateChangedDocType(final boolean focusDocumentsGridTable) {
        populateProcurementFacilityGrid(maImportedDocuments, focusDocumentsGridTable);
    }

    /*
     * Overriden methods.
     */
    @Override
    protected void windowActivated() {
        if (mbFirstActivation) {
            if (((SClientInterface) miClient).getSessionXXX().getCurrentCompanyBranchId() == 0) {
                // no branch selected in current user session:
                miClient.showMsgBoxWarning(SLibConstants.MSG_ERR_GUI_SESSION_BRANCH + "\n"
                        + "No se podrá importar semanas de bodega, hasta que se seleccione una sucursal de la empresa.");
            }

            super.windowActivated();
        }
    }

    @Override
    public void resetForm() {
        removeAllListeners();

        moTaxAccounts.clear();
        moTaxCatalog = null; // se vuelve a leer el catálogo de impuestos (nombres y tasas)
        moTaxAccountFailures.clear();
        moTaxAccountErrors.clear();

        moRecordSLocksMap = new HashMap<>();
        
        try {
            sAmeToken = SAvoUtils.loginToAvoOperationControl(miClient.getSession());
        } catch (Exception ex) {
            Logger.getLogger(SDialogImportProcurementFacility.class.getName()).log(Level.SEVERE, null, ex);
        }

        mnFormResult = 0;
        mbFirstActivation = true;

        mbExportPaymentRequests = false;
        
        jbToAccount.setEnabled(false);
        jtfRecordSelected.setText("");
        moCurrentRecord = null;
        
        jtfFolioRecord.setText("");
        jtfRecordPeriod.setText("");
        jtfRecordbranch.setText("");
        jtfRecordCostCenter.setText("");
        jbOpenRecord1.setEnabled(false);

        jcbMonths.setSelectedIndex(SLibTimeUtils.digestMonth(miClient.getSession().getCurrentDate())[1] - 1);
        moCalYear.setValue(SLibTimeUtils.digestYear(miClient.getSession().getCurrentDate())[0]);
        
        jckOnlyWithOutAccountFor.setSelected(false);
        jckOnlyWithOutAccountFor.setEnabled(true);

        actionPerformedClearWeeks();

        addAllListeners();
    }

    @Override
    public void addAllListeners() {
        jbShowWeeks.addActionListener(this);
        jbClearWeeksProcurements.addActionListener(this);
        jbOpenProcurementFacility.addActionListener(this);
        jbRecord.addActionListener(this);
        jbSelectAll.addActionListener(this);
        jbUnselectAll.addActionListener(this);
        jbToAccount.addActionListener(this);
        jbReverseAccounting.addActionListener(this);
        jbRejectWeek.addActionListener(this);
        jbOpenRecord1.addActionListener(this);
    }

    @Override
    public void removeAllListeners() {
        jbShowWeeks.removeActionListener(this);
        jbClearWeeksProcurements.removeActionListener(this);
        jbOpenProcurementFacility.removeActionListener(this);
        jbRecord.removeActionListener(this);
        jbSelectAll.removeActionListener(this);
        jbUnselectAll.removeActionListener(this);
        jbToAccount.removeActionListener(this);
        jbReverseAccounting.removeActionListener(this);
        jbRejectWeek.removeActionListener(this);
        jbOpenRecord1.removeActionListener(this);
    }

    @Override
    public void reloadCatalogues() {

    }

    @Override
    public void setRegistry(SDbRegistry registry) throws Exception {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

    @Override
    public SDbRegistry getRegistry() throws Exception {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

    @Override
    public SGuiValidation validateForm() {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }

    @Override
    public void windowClosed() {
        try {
            releaseAllRecordLocks();
        } catch (Exception ex) {
            Logger.getLogger(SDialogImportProcurementFacility.class.getName()).log(Level.SEVERE, null, ex);
        }
        super.windowClosed();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() instanceof JButton) {
            JButton button = (JButton) e.getSource();

            if (button == jbShowWeeks) {
                showMessageGetWeeks = true;
                actionShowWeeks();
            }
            else if (button == jbClearWeeksProcurements) {
                actionPerformedClearWeeks();
            }
            else if (button == jbOpenProcurementFacility) {
                actionOpenSelectedProcurementFacility();
            }
            else if (button == jbRecord) {
                actionPerformedPickRecord();
            }
            else if (button == jbSelectAll) {
                actionPerformedSelectAllWeeks();
            }
            else if (button == jbUnselectAll) {
                actionPerformedDeselectAllWeeks();
            }
            else if (button == jbToAccount) {
                showMessageGetWeeks = false;
                actionToAccount();
            }
            else if (button == jbReverseAccounting) {
                showMessageGetWeeks = false;
                actionReverseAccounting();
            }
            else if (button == jbRejectWeek) {
                actionRejectWeek();
            }
            else if (button == jbOpenRecord1) {
                openRecord();
            }
        }
    }

    @Override
    public void valueChanged(ListSelectionEvent e) {
        if (!e.getValueIsAdjusting()) {
            renderCurrentRecord();
        }
    }

    /**
     * Metodo para mostrar la información de la póliza de la semana seleccionada en la tabla
     */
    private void actionPerformedPickRecord() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-M");
        try {
            
            Date dMovementDate = sdf.parse(moCalYear.getValue().toString() + "-" + (jcbMonths.getSelectedIndex() + 1));
            moDialogRecordPicker.formReset();
            moDialogRecordPicker.setFilterKey(dMovementDate);
            moDialogRecordPicker.formRefreshOptionPane();
            moDialogRecordPicker.setFormVisible(true);
            
            if (moDialogRecordPicker.getFormResult() == SLibConstants.FORM_RESULT_OK) {
                SDataRecord selectedRecord = (SDataRecord) SDataUtilities.readRegistry((SClientInterface) miClient, SDataConstants.FIN_REC, moDialogRecordPicker.getSelectedPrimaryKey(), SLibConstants.EXEC_MODE_VERBOSE);
                
                releaseRecordLock(moCurrentRecord);
                gainRecordLock(selectedRecord);
                
                moCurrentRecord = selectedRecord;
                jtfRecordSelected.setText(
                    moCurrentRecord.getRecordPeriod() + " "
                    + moCurrentRecord.getDbmsBookkeepingCenterCode() + " "
                    + moCurrentRecord.getDbmsCompanyBranchCode() + " "
                    + moCurrentRecord.getRecordNumber()
                );
                
                jbToAccount.setEnabled(true);
            }
            
        } catch (ParseException ex) {
            Logger.getLogger(SDialogImportProcurementFacility.class.getName()).log(Level.SEVERE, null, ex);
        } catch (Exception ex) {
            Logger.getLogger(SDialogImportProcurementFacility.class.getName()).log(Level.SEVERE, null, ex);
            SLibUtils.showException(this, ex);
        }
    }
    
    private void refreshWeeksGrid() {
        int index = moImportationsGrid.getTable().getSelectedRow();
        moImportationsGrid.renderGridRows();
        moImportationsGrid.setSelectedGridRow(index);
    }
    
    private void actionPerformedSelectAllWeeks() {
        for (SGridRow row : moImportationsGrid.getModel().getGridRows()) {
            ((SImportProcurementFacility) row).ToAccount = true;
        }
        refreshWeeksGrid();
    }
    
    private void actionPerformedDeselectAllWeeks() {
        for (SGridRow row : moImportationsGrid.getModel().getGridRows()) {
            ((SImportProcurementFacility) row).ToAccount = false;
        }
        refreshWeeksGrid();
    }
    
    /**
     * Metodo para obtener los movimientos de todas las semanas seleccionadas para su contabilización
     * @param callback 
     * @param percentaje 
     * @param initPercentaje 
     */
    private void processGetMovements(final SProgressCallback callback, int percentaje, int initPercentaje) throws Exception {
        int countUpdated = 0;
        int total = arrfacilities.size();
        int countErros = 0;
        maBatchWeekMovProcurementFacility = new ArrayList<>();
        
        Statement statement = miClient.getSession().getStatement();

        try {
            // Iniciar el progreso
            startProgress();

            try {
                JsonNode responseJson = requestBatchMovements(arrfacilities);

                // Crear un mapa con FacilitySeasonWeekId como clave y mnSortingPosition como valor
                Map<Integer, Integer> sortingPositionMap = arrfacilities.stream()
                    .collect(Collectors.toMap(
                        facility -> facility.FacilitySeasonWeekId,
                        facility -> facility.mnSortingPosition,
                        (existing, replacement) -> existing // En caso de duplicados, mantener el primero
                    ));

                for (JsonNode jsonNode : responseJson) {
                    // Actualizar progreso
                    int progress = (int) ((++countUpdated / (double) Math.max(total, 1)) * percentaje);
                    callback.onProgress(progress);

                    maWeekMovProcurementFacility = new ArrayList<>();
                    JsonNode info = jsonNode.get("info");
                    JsonNode data = jsonNode.get("data");

                    SImportedBatchWeekMovProcurementFacility oBatchWeekMovProcurementFacility = parseBatchInfo(info);
                    String weekKey = getWeekKey(oBatchWeekMovProcurementFacility.getMnFacilitySeasonWeekId(), oBatchWeekMovProcurementFacility.getMnAccountingTypeId());
                    Set<String> usedEditKeys = new HashSet<>();

                    Optional<SImportProcurementFacility> procurementFacility = arrfacilities.stream()
                    .filter(p -> info.get("facility_season_week_id").asInt() == p.FacilitySeasonWeekId )
                    .findFirst();

                    SImportProcurementFacility oProcurementFacility = new SImportProcurementFacility();
                    if (procurementFacility.isPresent()) {
                        oProcurementFacility = procurementFacility.get();
                    }

                    moTaxAccountErrors.clear();

                    if (data.isArray()) {
                        for (JsonNode docNode : data) {

                            SImportWeekMovProcurementFacility oWeekMovProcurementFacility = new SImportWeekMovProcurementFacility(docNode, statement, (SClientInterface) miClient, oProcurementFacility);
                            oWeekMovProcurementFacility.setMnFacilitySeasonWeekId(info.get("facility_season_week_id").asInt());
                            SValidateMovementWeekProcurementFacility oValid = new SValidateMovementWeekProcurementFacility(miClient, oWeekMovProcurementFacility);

                            if (oValid.isValid()) {
                                maWeekMovProcurementFacility.add(oWeekMovProcurementFacility);
                            } else {
                                mbCanToAccount = false;
                                countErros += 1;
                                if(countErros < 10) {
                                    msErrorMessageToAccount += oValid.getErros();
                                }
                            }

                            // Impuestos del movimiento, con las ediciones manuales aplicadas
                            ArrayList<SImportWeekMovProcurementFacility> taxes = applyGeneratedEdits(weekKey, generateTax(oWeekMovProcurementFacility), usedEditKeys);
                            for (SImportWeekMovProcurementFacility taxe : taxes) {
                                oValid = new SValidateMovementWeekProcurementFacility(miClient, taxe);

                                if (oValid.isValid()) {
                                    maWeekMovProcurementFacility.add(taxe);
                                } else {
                                    mbCanToAccount = false;
                                    countErros += 1;
                                    if(countErros < 10) {
                                        msErrorMessageToAccount += oValid.getErros();
                                    }
                                }
                            }
                        }
                    }

                    // Sin la cuenta contable del impuesto no se puede contabilizar
                    if (!moTaxAccountErrors.isEmpty()) {
                        mbCanToAccount = false;
                        for (String error : moTaxAccountErrors) {
                            msErrorMessageToAccount += error;
                        }
                        moTaxAccountErrors.clear();
                    }

                    // Impuestos editados cuyo movimiento base ya no los genera: la edición manual prevalece
                    for (SImportWeekMovProcurementFacility taxe : getUnusedGeneratedEdits(weekKey, SImportWeekMovProcurementFacility.GENERATED_TAX, usedEditKeys)) {
                        SValidateMovementWeekProcurementFacility oValid = new SValidateMovementWeekProcurementFacility(miClient, taxe);

                        if (oValid.isValid()) {
                            maWeekMovProcurementFacility.add(taxe);
                        } else {
                            mbCanToAccount = false;
                            countErros += 1;
                            if(countErros < 10) {
                                msErrorMessageToAccount += oValid.getErros();
                            }
                        }
                    }

                    // Actualizar cada elemento de maWeekMovProcurementFacility
                    maWeekMovProcurementFacility.forEach(weekMov -> {
                        Integer sortingPosition = sortingPositionMap.get(weekMov.mnFacilitySeasonWeekId);
                        if (sortingPosition != null) {
                            weekMov.mnSortingPosition = sortingPosition;
                        }
                    });

                    // Contrapartidas, con las ediciones manuales aplicadas
                    ArrayList<SImportWeekMovProcurementFacility> counterpart = applyGeneratedEdits(weekKey, generateCounterpart(oBatchWeekMovProcurementFacility, maWeekMovProcurementFacility), usedEditKeys);
                    counterpart.addAll(getUnusedGeneratedEdits(weekKey, SImportWeekMovProcurementFacility.GENERATED_COUNTERPART, usedEditKeys));
                    maWeekMovProcurementFacility.addAll(counterpart);

                    oBatchWeekMovProcurementFacility.setMaWeekMovProcurementFacility(maWeekMovProcurementFacility);
                    maBatchWeekMovProcurementFacility.add(oBatchWeekMovProcurementFacility);
                }

                callback.onProgress(initPercentaje + percentaje);

            } catch (Exception ex) {
                throw new Exception(ex.getMessage());
            }

        } catch (Exception e) {
            throw e;
        } finally {

        }
    }

    /**
     * Solicita al portal AME los movimientos (y la información de caja) de las semanas indicadas.
     * @param facilities Semanas a consultar.
     * @return Arreglo JSON con un nodo { info, data } por semana.
     * @throws Exception
     */
    private JsonNode requestBatchMovements(final List<SImportProcurementFacility> facilities) throws Exception {
        int company_id = miClient.getSession().getConfigCompany().getCompanyId();
        StringBuilder jsonBody = new StringBuilder("[");

        for (int i = 0; i < facilities.size(); i++) {
            jsonBody
                .append("{")
                    .append("\"facility_season_week_id\": ").append(facilities.get(i).FacilitySeasonWeekId).append(", ")
                    .append("\"company_id\": ").append(company_id).append(", ")
                    .append("\"accounting_type_id\": ").append(facilities.get(i).accountingTypeId)
                .append("}");

            if (i < (facilities.size() - 1)) {
                jsonBody.append(",");
            }
        }
        jsonBody.append("]");

        ObjectMapper mapper = new ObjectMapper();
        String cleanToken = sAmeToken.trim().replaceAll("^\"|\"$", "");
        String responseBody = SExportUtils.requestSwapService(
            "",
            msSyncUrlGetMovements,
            SHttpConsts.METHOD_POST,
            jsonBody.toString(),
            "Bearer " + cleanToken,
            "",
            SSwapConsts.TIME_30_SEC
        );

        JsonNode responseJson = mapper.readTree(responseBody);

        if (responseJson.has("error")) {
            throw new Exception("Portal ame respondió: " + responseBody);
        }

        return responseJson;
    }

    /**
     * Lee el encabezado (info) de una semana devuelto por el portal AME.
     * @param info Nodo info.
     * @return Lote de la semana, sin movimientos.
     */
    private SImportedBatchWeekMovProcurementFacility parseBatchInfo(final JsonNode info) {
        SImportedBatchWeekMovProcurementFacility batch = new SImportedBatchWeekMovProcurementFacility();
        batch.setMnFacilitySeasonWeekId(info.get("facility_season_week_id").asInt());
        batch.setMnProcurementId(info.get("facility_id").asInt());
        batch.setMsProcurementName(info.get("facility_name").asText());
        batch.setMnWeekNumebr(info.get("week_number").asInt());
        batch.setMnAccountingTypeId(info.get("accounting_type_id").asInt());

        JsonNode cashHolding = info.path("cash_holding");
        if (!cashHolding.isEmpty()) {
            batch.setMnCashHoldingIdCob(cashHolding.get("id_cob").asInt());
            batch.setMnCashHoldingIdEnt(cashHolding.get("id_ent").asInt());
        } else {
            batch.setMnCashHoldingIdCob(0);
            batch.setMnCashHoldingIdEnt(0);
        }

        return batch;
    }

    /**
     * Obtiene del portal AME el encabezado de una semana (bodega, número de semana y caja),
     * necesario para generar sus contrapartidas.
     * @param facility Semana.
     * @return Lote de la semana, sin movimientos.
     * @throws Exception
     */
    public SImportedBatchWeekMovProcurementFacility requestBatchHeader(final SImportProcurementFacility facility) throws Exception {
        ArrayList<SImportProcurementFacility> facilities = new ArrayList<>();
        facilities.add(facility);

        JsonNode responseJson = requestBatchMovements(facilities);

        for (JsonNode jsonNode : responseJson) {
            JsonNode info = jsonNode.get("info");
            if (info != null && info.get("facility_season_week_id").asInt() == facility.FacilitySeasonWeekId && info.get("accounting_type_id").asInt() == facility.accountingTypeId) {
                return parseBatchInfo(info);
            }
        }

        throw new Exception("El portal AME no devolvió la información de la semana " + facility.WeekMonthNumber + " de la bodega " + facility.ProcurementFacilityName + ".");
    }

    /**
     * Clave de una semana para las ediciones manuales de renglones generados.
     * @param facilitySeasonWeekId
     * @param accountingTypeId
     * @return
     */
    public static String getWeekKey(final int facilitySeasonWeekId, final int accountingTypeId) {
        return facilitySeasonWeekId + "_" + accountingTypeId;
    }

    /**
     * Guarda (en memoria) la edición manual de un renglón generado. Prevalece sobre el renglón recalculado
     * hasta que se cierre la pantalla de bodegas.
     * @param facilitySeasonWeekId
     * @param accountingTypeId
     * @param row Renglón generado editado.
     */
    public void saveGeneratedEdit(final int facilitySeasonWeekId, final int accountingTypeId, final SImportWeekMovProcurementFacility row) {
        if (row == null || !row.isGenerated() || row.msGeneratedKey.isEmpty()) {
            return;
        }

        moGeneratedEdits
                .computeIfAbsent(getWeekKey(facilitySeasonWeekId, accountingTypeId), k -> new LinkedHashMap<>())
                .put(row.msGeneratedKey, row.duplicate());
    }

    /**
     * Guarda (en memoria) varias ediciones manuales de renglones generados de una semana.
     * @param facilitySeasonWeekId
     * @param accountingTypeId
     * @param rows Renglones generados editados.
     */
    public void saveGeneratedEdits(final int facilitySeasonWeekId, final int accountingTypeId, final Collection<SImportWeekMovProcurementFacility> rows) {
        if (rows != null) {
            for (SImportWeekMovProcurementFacility row : rows) {
                saveGeneratedEdit(facilitySeasonWeekId, accountingTypeId, row);
            }
        }
    }

    /**
     * Reemplaza los renglones generados que tengan una edición manual por dicha edición.
     * @param weekKey Clave de la semana.
     * @param generated Renglones recién generados.
     * @param usedEditKeys Acumula las claves de las ediciones aplicadas.
     * @return Renglones con las ediciones aplicadas.
     */
    private ArrayList<SImportWeekMovProcurementFacility> applyGeneratedEdits(final String weekKey, final ArrayList<SImportWeekMovProcurementFacility> generated, final Set<String> usedEditKeys) {
        return applyGeneratedEdits(moGeneratedEdits.get(weekKey), generated, usedEditKeys);
    }

    private ArrayList<SImportWeekMovProcurementFacility> applyGeneratedEdits(final Map<String, SImportWeekMovProcurementFacility> edits, final ArrayList<SImportWeekMovProcurementFacility> generated, final Set<String> usedEditKeys) {
        if (edits == null || edits.isEmpty()) {
            return generated;
        }

        ArrayList<SImportWeekMovProcurementFacility> result = new ArrayList<>();

        for (SImportWeekMovProcurementFacility row : generated) {
            SImportWeekMovProcurementFacility edited = edits.get(row.msGeneratedKey);

            if (edited != null) {
                result.add(edited.duplicate());
                usedEditKeys.add(row.msGeneratedKey);
            }
            else {
                result.add(row);
            }
        }

        return result;
    }

    /**
     * Ediciones manuales que ya no corresponden a ningún renglón generado (p. ej., se quitó el IVA del movimiento base).
     * Como la edición manual prevalece, se siguen incluyendo.
     * @param weekKey Clave de la semana.
     * @param generatedType Tipo de renglón generado.
     * @param usedEditKeys Claves de las ediciones ya aplicadas; se le agregan las devueltas.
     * @return
     */
    private ArrayList<SImportWeekMovProcurementFacility> getUnusedGeneratedEdits(final String weekKey, final int generatedType, final Set<String> usedEditKeys) {
        return getUnusedGeneratedEdits(moGeneratedEdits.get(weekKey), generatedType, usedEditKeys);
    }

    private ArrayList<SImportWeekMovProcurementFacility> getUnusedGeneratedEdits(final Map<String, SImportWeekMovProcurementFacility> edits, final int generatedType, final Set<String> usedEditKeys) {
        ArrayList<SImportWeekMovProcurementFacility> result = new ArrayList<>();

        if (edits != null) {
            for (Map.Entry<String, SImportWeekMovProcurementFacility> entry : edits.entrySet()) {
                if (entry.getValue().mnGeneratedType == generatedType && !usedEditKeys.contains(entry.getKey())) {
                    result.add(entry.getValue().duplicate());
                    usedEditKeys.add(entry.getKey());
                }
            }
        }

        return result;
    }

    /**
     * Genera los renglones de impuestos y contrapartidas de una semana para su vista previa,
     * con las ediciones manuales aplicadas.
     * @param batch Encabezado de la semana (ver requestBatchHeader).
     * @param baseMovements Movimientos de la semana que vienen del portal.
     * @return Renglones generados: primero impuestos, después contrapartidas.
     */
    public ArrayList<SImportWeekMovProcurementFacility> buildGeneratedMovements(final SImportedBatchWeekMovProcurementFacility batch, final List<SImportWeekMovProcurementFacility> baseMovements) {
        return buildGeneratedMovements(batch, baseMovements, null);
    }

    /**
     * Genera los renglones de impuestos y contrapartidas de una semana para su vista previa,
     * con las ediciones manuales aplicadas.
     * @param batch Encabezado de la semana (ver requestBatchHeader).
     * @param baseMovements Movimientos de la semana que vienen del portal.
     * @param pendingEdits Ediciones aún no guardadas (del diálogo de la semana); prevalecen sobre las ya guardadas. Puede ser null.
     * @return Renglones generados: primero impuestos, después contrapartidas.
     */
    public ArrayList<SImportWeekMovProcurementFacility> buildGeneratedMovements(final SImportedBatchWeekMovProcurementFacility batch, final List<SImportWeekMovProcurementFacility> baseMovements,
            final Map<String, SImportWeekMovProcurementFacility> pendingEdits) {
        return buildMovements(batch, baseMovements, pendingEdits, false);
    }

    /**
     * Arma la vista previa completa de una semana: cada movimiento del portal seguido de sus renglones de impuestos
     * (IVA y retenciones), y al final las contrapartidas. Las ediciones manuales se aplican igual que en buildGeneratedMovements.
     * @param batch Encabezado de la semana (ver requestBatchHeader).
     * @param baseMovements Movimientos de la semana que vienen del portal.
     * @param pendingEdits Ediciones aún no guardadas (del diálogo de la semana); prevalecen sobre las ya guardadas. Puede ser null.
     * @return movimiento 1, impuestos del movimiento 1, movimiento 2, impuestos del movimiento 2, ..., contrapartidas.
     */
    public ArrayList<SImportWeekMovProcurementFacility> buildPreviewMovements(final SImportedBatchWeekMovProcurementFacility batch, final List<SImportWeekMovProcurementFacility> baseMovements,
            final Map<String, SImportWeekMovProcurementFacility> pendingEdits) {
        return buildMovements(batch, baseMovements, pendingEdits, true);
    }

    /**
     * Genera los renglones de impuestos y contrapartidas de una semana, con las ediciones manuales aplicadas.
     * @param includeBaseMovements Si es true, cada movimiento del portal se incluye en el resultado seguido de sus impuestos.
     */
    private ArrayList<SImportWeekMovProcurementFacility> buildMovements(final SImportedBatchWeekMovProcurementFacility batch, final List<SImportWeekMovProcurementFacility> baseMovements,
            final Map<String, SImportWeekMovProcurementFacility> pendingEdits, final boolean includeBaseMovements) {
        String weekKey = getWeekKey(batch.getMnFacilitySeasonWeekId(), batch.getMnAccountingTypeId());
        LinkedHashMap<String, SImportWeekMovProcurementFacility> edits = new LinkedHashMap<>();

        if (moGeneratedEdits.get(weekKey) != null) {
            edits.putAll(moGeneratedEdits.get(weekKey));
        }
        if (pendingEdits != null) {
            edits.putAll(pendingEdits);
        }

        Set<String> usedEditKeys = new HashSet<>();
        ArrayList<SImportWeekMovProcurementFacility> taxes = new ArrayList<>();
        ArrayList<SImportWeekMovProcurementFacility> result = new ArrayList<>();

        for (SImportWeekMovProcurementFacility base : baseMovements) {
            ArrayList<SImportWeekMovProcurementFacility> baseTaxes = applyGeneratedEdits(edits, generateTax(base), usedEditKeys);
            taxes.addAll(baseTaxes);

            // Cada movimiento seguido de sus impuestos (IVA y retenciones)
            if (includeBaseMovements) {
                result.add(base);
            }
            result.addAll(baseTaxes);
        }

        // Ediciones de impuestos que ya no corresponden a ningún movimiento recalculado: al final de los impuestos
        ArrayList<SImportWeekMovProcurementFacility> unusedTaxes = getUnusedGeneratedEdits(edits, SImportWeekMovProcurementFacility.GENERATED_TAX, usedEditKeys);
        taxes.addAll(unusedTaxes);
        result.addAll(unusedTaxes);

        ArrayList<SImportWeekMovProcurementFacility> allMovements = new ArrayList<>(baseMovements);
        allMovements.addAll(taxes);

        ArrayList<SImportWeekMovProcurementFacility> counterparts = applyGeneratedEdits(edits, generateCounterpart(batch, allMovements), usedEditKeys);
        counterparts.addAll(getUnusedGeneratedEdits(edits, SImportWeekMovProcurementFacility.GENERATED_COUNTERPART, usedEditKeys));

        result.addAll(counterparts);

        return result;
    }
    
    /**
     * Metodo para marcar como contabilizado/sin contabilizar una semana en el portal de AME
     * @param facilityWeekId 
     * @param accounting_type_id
     * @param action
     */
    private void processPostToggleAccounting(int facilityWeekId, int accounting_type_id, boolean action, ArrayList<SImportWeekMovProcurementFacility> arrWeekMov) throws Exception {
        int company_id = miClient.getSession().getConfigCompany().getCompanyId();

        try {
            // Iniciar el progreso
            startProgress();
            
            int[] idsUnicos = arrWeekMov.stream()
                                .map(SImportWeekMovProcurementFacility::getId)
                                .filter(id -> id != null && id != 0)
                                .distinct()
                                .mapToInt(Integer::intValue)
                                .toArray();
            
            
            String movements = ", \"movements\": [";

            for (int i = 0; i < idsUnicos.length; i++) {
                if (i > 0) {
                    movements += ", ";
                }
                movements += "{ \"id\": " + idsUnicos[i] + ", \"status\": " + (action ? 2 : 3) + " }";
            }

            movements += " ]";

            // Construir el JSON de manera más eficiente
            StringBuilder jsonBody = new StringBuilder("");

                // Construir el objeto JSON
                jsonBody
                    .append("{")
                        .append("\"facility_season_week_id\": ").append(facilityWeekId).append(",")
                        .append("\"company_erp_id\": ").append(company_id).append(",")
                        .append("\"action\": ").append( action ? 1 : 0 ).append(",")
                        .append("\"accounting_type_id\": ").append(accounting_type_id)
                        .append(movements)
                    .append("}");

            // Hacer la petición HTTP
            try {
                ObjectMapper mapper = new ObjectMapper();
                String cleanToken = sAmeToken.trim().replaceAll("^\"|\"$", "");
                String responseBody = SExportUtils.requestSwapService(
                    "", 
                    msSyncUrlPostToggleAccounting,
                    SHttpConsts.METHOD_POST, 
                    jsonBody.toString(), 
                    "Bearer " + cleanToken, 
                    "", 
                    SSwapConsts.TIME_30_SEC
                );

                JsonNode responseJson = mapper.readTree(responseBody);

                if (responseJson.has("error")) {
                    throw new Exception("Portal ame respondió: " + responseBody);
                }
            } catch (Exception ex) {
                throw new Exception(ex.getMessage());
            }

        } catch (Exception e) {
            throw e;
        } finally {
            
        }
    }
    
    /**
     * Metodo para guardar los renglones en la póliza y guardar la relación de
     * semana contabilizada vs póliza
     *
     * @param callback
     * @param percentaje 
     * @param initPercentaje 
     */
    private void processWeeksToAccount(final SProgressCallback callback, int percentaje, int initPercentaje) throws Exception {
        if (!mbCanToAccount) {
            throw new Exception(msErrorMessageToAccount);
        }
        int countUpdated = 0;
        int total = arrfacilities.size();
        Connection con = miClient.getSession().getStatement().getConnection();
        startProgress();
        
        for (SImportedBatchWeekMovProcurementFacility oBatchWeekMovProcurementFacility : maBatchWeekMovProcurementFacility) {
            ArrayList<SImportWeekMovProcurementFacility> arrWeekMov = oBatchWeekMovProcurementFacility.getMaWeekMovProcurementFacility();
            int sortPosition = moCurrentRecord.getLastSortingPosition();
            for (SImportWeekMovProcurementFacility otWeekProcurementFacility : arrWeekMov) {
                sortPosition += 1;
                int progress = (int) ((++countUpdated / (double) total) * percentaje);
                callback.onProgress(progress);
                moFinRecordEntry = new SFinRecordEntry();

                moFinRecordEntry.AccountId = otWeekProcurementFacility.oDataAccount.getPkAccountIdXXX();
                moFinRecordEntry.Account = otWeekProcurementFacility.getDataAccount();
                moFinRecordEntry.AccountMajor = otWeekProcurementFacility.getDataAccountMajor();
                moFinRecordEntry.Concept = otWeekProcurementFacility.Concept;
                moFinRecordEntry.Debit = otWeekProcurementFacility.totalSinIva != 0 ? otWeekProcurementFacility.totalSinIva : otWeekProcurementFacility.Debe;
                moFinRecordEntry.Credit = otWeekProcurementFacility.Haber;
                moFinRecordEntry.ExchangeRate = 1;
                moFinRecordEntry.ExchangeRateSystem = 1;
                moFinRecordEntry.DebitCy = otWeekProcurementFacility.totalSinIva != 0 ? otWeekProcurementFacility.totalSinIva : otWeekProcurementFacility.Debe;
                moFinRecordEntry.CreditCy = otWeekProcurementFacility.Haber;
                moFinRecordEntry.CurId = otWeekProcurementFacility.oCurrency.Id;
                moFinRecordEntry.IsExchangeDifference = false;
                moFinRecordEntry.IsSystem = true;
                moFinRecordEntry.IsDeleted = false;
                moFinRecordEntry.Reference = otWeekProcurementFacility.Reference;
                moFinRecordEntry.IsReferenceTax = false;
                
                // Ítem: el del movimiento; ítem auxiliar: el aux_item, si viene
                moFinRecordEntry.ItemKey = otWeekProcurementFacility.Item != null ? otWeekProcurementFacility.Item.Id : 0;
                moFinRecordEntry.ItemAuxKey= otWeekProcurementFacility.ItemAuxPurchaseExpense != null ? otWeekProcurementFacility.ItemAuxPurchaseExpense.Id : 0;

                if (moFinRecordEntry.ItemAuxKey != 0 && moFinRecordEntry.ItemKey == 0) {
                    // SFinRecordUtils.composeRecordEntry solo pone el ítem auxiliar si hay ítem
                    Logger.getLogger(SDialogImportProcurementFacility.class.getName()).log(Level.WARNING,
                            "El movimiento {0} trae ítem auxiliar ({1}) pero no ítem; el ítem auxiliar no se llevará a la póliza.",
                            new Object[] { otWeekProcurementFacility.Id, moFinRecordEntry.ItemAuxKey });
                }
                
                moFinRecordEntry.Quantity = otWeekProcurementFacility.Stock_in;
                moFinRecordEntry.Year = moCalYear.getValue();
                moFinRecordEntry.CostCenter =  otWeekProcurementFacility.oDataCostCenter != null ? otWeekProcurementFacility.oDataCostCenter.getPkCostCenterIdXXX() : "";
                moFinRecordEntry.IsBizPartnerRequired = otWeekProcurementFacility.oDataAccountMajor.getIsRequiredBizPartner();

                if (otWeekProcurementFacility.getDataBizPartner() != null) {
                    moFinRecordEntry.BizPartnerId = otWeekProcurementFacility.getDataBizPartner().getPkBizPartnerId();
                    SDataBizPartner bp = (SDataBizPartner) SDataUtilities.readRegistry((SClientInterface) miClient, SDataConstants.BPSU_BP, new int[] {otWeekProcurementFacility.getDataBizPartner().getPkBizPartnerId()}, SLibConstants.EXEC_MODE_VERBOSE);
                    moFinRecordEntry.IsForegn = !bp.getFiscalFrgId().isEmpty();
                }
                
                if (otWeekProcurementFacility.getDataAccountCash() != null) {
                    moFinRecordEntry.EntityKey = new int[] {otWeekProcurementFacility.getDataAccountCash().getPkCompanyBranchId(), otWeekProcurementFacility.getDataAccountCash().getPkAccountCashId()};
                }
                
                // Los renglones de impuestos son efectivamente pagados (IsTaxCash): así el tipo de movimiento de sistema
                // es FINS_TP_SYS_MOV_TAX_DBT / TAX_CDT y no TAX_DBT_PEND / TAX_CDT_PEND.
                // Los renglones de IVA y retenciones no llevan RFC ocasional
                if (otWeekProcurementFacility.getIsTrans1()) {
                    moFinRecordEntry.TaxKey = otWeekProcurementFacility.getTaxKeyTrans1();
                    moFinRecordEntry.IsTaxCash = true;
                    moFinRecordEntry.OccasionalFiscalId = otWeekProcurementFacility.getOccasionalFiscalId();
                }
                if (otWeekProcurementFacility.getIsTrans2()) {
                    moFinRecordEntry.TaxKey = otWeekProcurementFacility.getTaxKeyTrans2();
                    moFinRecordEntry.IsTaxCash = true;
                    moFinRecordEntry.OccasionalFiscalId = otWeekProcurementFacility.getOccasionalFiscalId();
                }
                if (otWeekProcurementFacility.getIsTrans3()) {
                    moFinRecordEntry.TaxKey = otWeekProcurementFacility.getTaxKeyTrans3();
                    moFinRecordEntry.IsTaxCash = true;
                    moFinRecordEntry.OccasionalFiscalId = otWeekProcurementFacility.getOccasionalFiscalId();
                }
                if (otWeekProcurementFacility.getIsRetention1()) {
                    moFinRecordEntry.TaxKey = otWeekProcurementFacility.getTaxKeyRetention1();
                    moFinRecordEntry.IsTaxCash = true;
                }
                if (otWeekProcurementFacility.getIsRetention2()) {
                    moFinRecordEntry.TaxKey = otWeekProcurementFacility.getTaxKeyRetention2();
                    moFinRecordEntry.IsTaxCash = true;
                }

                SDataRecordEntry moRecordEntry = SFinRecordUtils.composeRecordEntry((SClientInterface) miClient, null, moFinRecordEntry);
                
                moRecordEntry.setPkYearId(moCurrentRecord.getPkYearId());
                moRecordEntry.setPkPeriodId(moCurrentRecord.getPkPeriodId());
                moRecordEntry.setPkBookkeepingCenterId(moCurrentRecord.getPkBookkeepingCenterId());
                moRecordEntry.setPkRecordTypeId(moCurrentRecord.getPkRecordTypeId());
                moRecordEntry.setPkNumberId(moCurrentRecord.getPkNumberId());
                moRecordEntry.setUserId(otWeekProcurementFacility.getMnSortingPosition());
                moRecordEntry.setSortingPosition(sortPosition);
                moCurrentRecord.getDbmsRecordEntries().add(moRecordEntry);
            }
            
            if (arrWeekMov.size() > 0) {
                Optional<SImportProcurementFacility> optionalFacility = arrfacilities.stream()
                    .filter(obj ->
                            obj.FacilitySeasonWeekId == oBatchWeekMovProcurementFacility.getMnFacilitySeasonWeekId() &&
                            obj.accountingTypeId == oBatchWeekMovProcurementFacility.getMnAccountingTypeId()
                    )
                    .findFirst();

                if (!optionalFacility.isPresent()) {
                    // Sin semana no hay relación: no guardar la póliza para no dejarla huérfana
                    moCurrentRecord.read(moCurrentRecord.getPrimaryKey(), miClient.getSession().getStatement());
                    throw new Exception("No se encontró la semana " + oBatchWeekMovProcurementFacility.getMnFacilitySeasonWeekId()
                            + " para relacionarla con la póliza.");
                }

                SImportProcurementFacility oFacility = optionalFacility.get();
                boolean autoCommit = con.getAutoCommit();

                try {
                    con.setAutoCommit(false);

                    // 1. Guardar póliza con sus renglones
                    if (moCurrentRecord.save(con) != SLibConstants.DB_ACTION_SAVE_OK) {
                        throw new Exception("No fue posible guardar la póliza." + composeRecordSaveError(moCurrentRecord));
                    }

                    // 2. Guardar la relación semana-póliza
                    SDataFacilityRec oFacilityRec = new SDataFacilityRec();
                    oFacilityRec.setMnRecYear(oFacility.Year);
                    oFacilityRec.setMnRecMonth(oFacility.MonthNumber);
                    oFacilityRec.setMnRecWeek(oFacility.WeekMonthNumber);
                    oFacilityRec.setMnExtDataId(oFacility.FacilitySeasonWeekId);
                    oFacilityRec.setMnUserId(oFacility.mnSortingPosition);
                    oFacilityRec.setMnFkExtFacility(oFacility.ProcurementFacilityId);
                    oFacilityRec.setMnFkRecYear(moCurrentRecord.getPkYearId());
                    oFacilityRec.setMnFkRecPer(moCurrentRecord.getPkPeriodId());
                    oFacilityRec.setMnFkRecBkc(moCurrentRecord.getPkBookkeepingCenterId());
                    oFacilityRec.setMsFkRecTpRec(moCurrentRecord.getPkRecordTypeId());
                    oFacilityRec.setMnFkRecNum(moCurrentRecord.getPkNumberId());
                    oFacilityRec.setMnFkUserNewId(miClient.getSession().getUser().getPkUserId());
                    oFacilityRec.setMnFkUserEditId(miClient.getSession().getUser().getPkUserId());
                    oFacilityRec.setMnFkUserDeleteId(miClient.getSession().getUser().getPkUserId());
                    oFacilityRec.setMnAccountingTypeId(oFacility.accountingTypeId);

                    if (oFacilityRec.save(con) != SLibConstants.DB_ACTION_SAVE_OK) {
                        throw new Exception("No fue posible guardar la relación de la semana con la póliza.");
                    }

                    // 3. Notificar al portal; si falla, se revierte todo lo anterior
                    processPostToggleAccounting(oFacility.FacilitySeasonWeekId, oFacility.accountingTypeId, true, arrWeekMov);

                    con.commit();
                }
                catch (Exception e) {
                    con.rollback();
                    // La póliza en memoria quedó con renglones que ya no existen en BD: recargarla
                    moCurrentRecord.read(moCurrentRecord.getPrimaryKey(), miClient.getSession().getStatement());
                    throw e;
                }
                finally {
                    con.setAutoCommit(autoCommit);
                }

                // Solo marcar en memoria cuando todo quedó confirmado
                oFacility.setIsAccountedFor(true);
                oFacility.setMoRecord(moCurrentRecord);
                oFacility.setToAccount(false);
            }
            
        }

        callback.onProgress(initPercentaje + percentaje);
    }
   
    /**
     * Metodo para descontabilizar semanas de la póliza
     *
     * @param callback
     * @param percentaje 
     * @param initPercentaje 
     */
    private boolean reverseAccounting(final SProgressCallback callback, int percentaje, int initPercentaje) throws SQLException {
        arrDataFacilityRec = new ArrayList<>();
        mbCanToAccount = true;
        msErrorMessageToAccount = "";
        
        Statement statement = miClient.getSession().getStatement();
        Connection con = miClient.getSession().getStatement().getConnection();
        
        int countUpdated = 0;
        int total = arrfacilities.size();
        
        boolean result = true;
        int userId = miClient.getSession().getUser().getPkUserId();

        try {
            for (int i = 0; i < maImportedDocuments.size(); i++) {
                SImportProcurementFacility ProcurementFacility = maImportedDocuments.get(i);
                if (!(ProcurementFacility.ToAccount && ProcurementFacility.isAccountedFor)) {
                    continue;
                }

                int progress = (int) ((++countUpdated / (double) Math.max(total, 1)) * percentaje);
                callback.onProgress(progress);

                String weekLabel = "La semana " + ProcurementFacility.WeekMonthNumber
                        + " de la bodega " + ProcurementFacility.ProcurementFacilityName;
                boolean autoCommit = con.getAutoCommit();

                try {
                    SDataFacilityRec oDataFacilityRec = new SDataFacilityRec();
                    if (oDataFacilityRec.findByExtDataId(ProcurementFacility.FacilitySeasonWeekId, ProcurementFacility.accountingTypeId, statement) != SLibConstants.DB_ACTION_READ_OK) {
                        throw new Exception("no tiene relación con ninguna póliza.");
                    }

                    SDataRecord record = new SDataRecord();
                    if (record.read(new Object[] {
                            oDataFacilityRec.getMnFkRecYear(),
                            oDataFacilityRec.getMnFkRecPer(),
                            oDataFacilityRec.getMnFkRecBkc(),
                            oDataFacilityRec.getMsFkRecTpRec(),
                            oDataFacilityRec.getMnFkRecNum()
                        }, statement) != SLibConstants.DB_ACTION_READ_OK) {
                        throw new Exception("no fue posible leer su póliza.");
                    }

                    gainRecordLock(record);

                    if (!SDataUtilities.isPeriodOpen((SClientInterface) miClient, record.getDate())) {
                        throw new Exception(SLibConstants.MSG_ERR_GUI_PER_CLOSE + " (" + record.getDate().toString() + ")");
                    }

                    Optional<SImportedBatchWeekMovProcurementFacility> optionalBatch = maBatchWeekMovProcurementFacility.stream()
                            .filter(obj ->
                                    obj.getMnFacilitySeasonWeekId() == ProcurementFacility.FacilitySeasonWeekId &&
                                    obj.getMnAccountingTypeId() == ProcurementFacility.accountingTypeId
                            )
                            .findFirst();

                    if (!optionalBatch.isPresent()) {
                        throw new Exception("no se obtuvieron sus movimientos del portal.");
                    }

                    con.setAutoCommit(false);

                    // 1. Eliminar los renglones de la semana en la póliza
                    for (SDataRecordEntry entry : record.getDbmsRecordEntries()) {
                        if (entry.getUserId() == oDataFacilityRec.getMnUserId() && !entry.getIsDeleted()) {
                            entry.setIsDeleted(true);
                            entry.setFkUserDeleteId(userId);
                            if (entry.save(con) != SLibConstants.DB_ACTION_SAVE_OK) {
                                throw new Exception("no fue posible eliminar los renglones de la póliza.");
                            }
                        }
                    }

                    // 2. Eliminar la relación semana-póliza
                    oDataFacilityRec.setMnFkUserDeleteId(userId);
                    if (oDataFacilityRec.delete(con) != SLibConstants.DB_ACTION_DELETE_OK) {
                        throw new Exception("no fue posible eliminar la relación con la póliza.");
                    }

                    // 3. Notificar al portal; si falla, se revierte todo lo anterior
                    processPostToggleAccounting(ProcurementFacility.FacilitySeasonWeekId, ProcurementFacility.accountingTypeId, false, optionalBatch.get().getMaWeekMovProcurementFacility());

                    con.commit();

                    // Solo actualizar en memoria cuando todo quedó confirmado
                    ProcurementFacility.setToAccount(false);
                    ProcurementFacility.setIsAccountedFor(false);
                    ProcurementFacility.setMoRecord(null);
                }
                catch (Exception ex) {
                    if (!con.getAutoCommit()) {
                        con.rollback();
                    }
                    result = false;
                    msErrorMessageToAccount += weekLabel + ": " + ex.getMessage() + "\n";
                    Logger.getLogger(SDialogImportProcurementFacility.class.getName()).log(Level.SEVERE, null, ex);
                }
                finally {
                    con.setAutoCommit(autoCommit);
                }
            }
        }
        finally {
            try {
                releaseAllRecordLocks();
            } catch (Exception ex) {
                Logger.getLogger(SDialogImportProcurementFacility.class.getName()).log(Level.SEVERE, null, ex);
            }
        }

        callback.onProgress(initPercentaje + percentaje);

        return result;
    }
    
    /**
     * Metodo principal para descontabilizar las semanas
     */
    private void actionReverseAccounting() {
        try {
            jbReverseAccounting.setEnabled(false);
            arrfacilities = new ArrayList<>();
            msErrorMessageToAccount = "";
            mbCanToAccount = true;
            
            int countFacility = 0;
            
            for (int i = 0; i < maImportedDocuments.size(); i++) {
                SImportProcurementFacility ProcurementFacility = maImportedDocuments.get(i);
                if(ProcurementFacility.ToAccount){
                    countFacility += 1;
                    if (ProcurementFacility.isAccountedFor) {
                        arrfacilities.add(ProcurementFacility);
                    } else {
                        mbCanToAccount = false;
                        if (countFacility <= 10) {
                            msErrorMessageToAccount += "La Semana: " 
                                    + ProcurementFacility.WeekMonthNumber 
                                    + " de la bodega: " + ProcurementFacility.ProcurementFacilityName
                                    + " no ha sido contabilizada." + "\n";
                            jbReverseAccounting.setEnabled(true);
                        }
                    }
                }
            }
            
            if (countFacility < 1) {
                miClient.showMsgBoxWarning("Seleccione al menos una semana para descontabilizar.");
                jbReverseAccounting.setEnabled(true);
                return;
            }
            
            if (!mbCanToAccount) {
                miClient.showMsgBoxWarning(msErrorMessageToAccount);
                jbReverseAccounting.setEnabled(true);
                return;
            }

            initProgress();

            SwingWorker<Void, Integer> worker = new SwingWorker<Void, Integer>() {

                @Override
                protected Void doInBackground() throws Exception {
                    processGetMovements(progress -> {
                        publish(progress);
                    }, 50, 0);
                    
                    reverseAccounting(progress -> {
                        publish(progress);
                    }, 100, 0);
                    
                    return null;
                }

                @Override
                protected void process(List<Integer> chunks) {
                    int latest = chunks.get(chunks.size() - 1);
                    jProgressBar.setValue(latest);
                }

                @Override
                protected void done() {
                    clearProgress();
                    jbReverseAccounting.setEnabled(true);

                    try {
                        get(); // propaga cualquier excepción de doInBackground
                    } catch (Exception e) {
                        handleShowException(e.getCause() instanceof Exception ? (Exception) e.getCause() : e);
                    }

                    if (!msErrorMessageToAccount.isEmpty()) {
                        miClient.showMsgBoxWarning("Las siguientes semanas no se descontabilizaron:\n" + msErrorMessageToAccount);
                        msErrorMessageToAccount = "";
                    }

                    try {
                        actionShowWeeks();
                    } catch (Exception e) {
                        handleShowException(e);
                    }
                }
            };

            worker.execute();
        } catch (Exception e) {
            jbReverseAccounting.setEnabled(true);
            Logger.getLogger(SDialogImportProcurementFacility.class.getName()).log(Level.SEVERE, null, e);
            handleShowException(e);
        }
    }
    
    /**
     * Metodo principal para contabilizar las semanas seleccionadas
     */
    private void actionToAccount() {
        try {
            jbToAccount.setEnabled(false);
            arrfacilities = new ArrayList<>();
            mbCanToAccount = true;
            msErrorMessageToAccount = "";
            int countFacility = 0;
            
            Vector<SDataRecordEntry> entryes = moCurrentRecord.getDbmsRecordEntries();
            int lastSortingPosition = 0;
            for (SDataRecordEntry entry : entryes) {
                if (entry.getUserId() > lastSortingPosition) {
                    lastSortingPosition = entry.getUserId();
                }
            }
        
            for (int i = 0; i < maImportedDocuments.size(); i++) {
                SImportProcurementFacility ProcurementFacility = maImportedDocuments.get(i);
                countFacility += 1;
                if(ProcurementFacility.ToAccount){
                    
                    int status = ProcurementFacility.getStatusId();
                    int statusApproval = ProcurementFacility.getStatusApproval();
                    int statuPartialAccount = ProcurementFacility.getSTATUS_PARTIAL_ACCOUNT();

                    if (statusApproval != status && statuPartialAccount != statuPartialAccount) {
                        miClient.showMsgBoxWarning("La semana " 
                                        + ProcurementFacility.getWeekMonthNumber() 
                                        + " de " 
                                        + ProcurementFacility.getProcurementFacilityName() 
                                        +  " no ha sido aprovada, no se puede contabilizar."
                        );
                        jbToAccount.setEnabled(true);
                        return;
                    }
                    
                    if (!ProcurementFacility.isAccountedFor) {
                        lastSortingPosition += 1;
                        ProcurementFacility.setMnSortingPosition(lastSortingPosition);
                        arrfacilities.add(ProcurementFacility);
                    } else {
                        mbCanToAccount = false;
                        if (countFacility <= 10) {
                            msErrorMessageToAccount += "La Semana: " 
                                    + ProcurementFacility.WeekMonthNumber 
                                    + " de la bodega: " + ProcurementFacility.ProcurementFacilityName
                                    + " ya ha sido contabilizada." + "\n";
                            jbToAccount.setEnabled(true);
                        }
                    }
                }
            }
            
            if (arrfacilities.size() < 1) {
                miClient.showMsgBoxWarning("Seleccione al menos una semana para contabilizar.");
                jbToAccount.setEnabled(true);
                return;
            }
            
            if (!mbCanToAccount) {
                miClient.showMsgBoxWarning(msErrorMessageToAccount);
                jbToAccount.setEnabled(true);
                return;
            }
            
            initProgress();

            SwingWorker<Void, Integer> worker = new SwingWorker<Void, Integer>() {

                @Override
                protected Void doInBackground() throws Exception {
                    processGetMovements(progress -> {
                        publish(progress);
                    }, 50, 0);
                    
                    processWeeksToAccount(progress -> {
                        publish(progress);
                    }, 100, 50);
                    
                    return null;
                }

                @Override
                protected void process(List<Integer> chunks) {
                    int latest = chunks.get(chunks.size() - 1);
                    jProgressBar.setValue(latest);
                }

                @Override
                protected void done() {
                    clearProgress();
                    jbToAccount.setEnabled(true);

                    try {
                        get(); // propaga cualquier excepción de doInBackground
                    } catch (Exception e) {
                        handleShowException(e.getCause() instanceof Exception ? (Exception) e.getCause() : e);
                    }

                    try {
                        actionShowWeeks();
                    } catch (Exception e) {
                        handleShowException(e);
                    }
                }
            };
            
            worker.addPropertyChangeListener(evt -> {
                if ("state".equals(evt.getPropertyName()) && 
                    SwingWorker.StateValue.DONE == evt.getNewValue()) {
                    // El worker ya terminó, la UI se actualizará en done()
                }
            });


            worker.execute();

        } catch (Exception e) {
            handleShowException(e);
            jbToAccount.setEnabled(true);
        }
    }
    
    private void gainRecordLock(SDataRecord record) throws Exception {
        SLock slock = moRecordSLocksMap.get(record.getRecordPrimaryKey());
        if (slock == null) {
            slock = SLockUtils.gainLock((SClientInterface) miClient, SDataConstants.FIN_REC, record.getPrimaryKey(), record.getRegistryTimeout());
            if (slock != null) {
                moRecordSLocksMap.put(record.getRecordPrimaryKey(), slock);
            }
        }
    }
    
    private void releaseRecordLock(SDataRecord record) throws Exception {
        if (record != null) {
            SLock slock = moRecordSLocksMap.get(record.getRecordPrimaryKey());            
            if (slock != null) {
                SLockUtils.releaseLock((SClientInterface) miClient, slock);
                moRecordSLocksMap.remove(record.getRecordPrimaryKey());
            }
        }
    }
    
    private void releaseAllRecordLocks() throws Exception {
        String exception = "";
        
        ArrayList<SLock> slocks = new ArrayList<>(moRecordSLocksMap.values());
        for (int index = 0; index < slocks.size(); index++) {
            try {
                SLockUtils.releaseLock((SClientInterface) miClient, slocks.get(index));
            }
            catch (Exception e) {
                exception += (exception.isEmpty() ? "" : "\n") + e;
            }
        }
        
        if (!exception.isEmpty()) {
            throw new Exception(exception);
        }
    }
    
    /**
     * Metodo para rechazar una semana en el portal AME
     */
    private void actionRejectWeek() {
        SServicesUtils.RejectData rejectData = SServicesUtils.askForRejectData(miClient.getSession());
        String confirm;
        if (rejectData != null) {
            SImportProcurementFacility oProcurement = getSelectedProcurementFacility();

            if (oProcurement == null) {
                miClient.showMsgBoxWarning(SGridConsts.MSG_SELECT_ROW);
                return;
            }

            confirm ="Se rechazará la semana " + oProcurement.WeekMonthNumber + " \n"
                    + "de la bodega: " + oProcurement.ProcurementFacilityName + ",\n"
                    + "con los siguientes comentarios:\n"
                    + "\"" + rejectData.Notes + "\"\n"
                    + SGuiConsts.MSG_CNF_CONT;
            
            if (miClient.showMsgBoxConfirm(confirm) == JOptionPane.YES_OPTION) {
                //enviar a rechazar y recargar tabla
            }
        }
    }
    
    /** Categoría de contrapartida para los movimientos que no encajan en ninguna categoría de checkAccountType. */
    private static final String COUNTERPART_CATEGORY_OTHER = "otros_movimientos_caja";

    /**
     * Metodo para generar las contrapartidas de la póliza.
     * Por cada categoría (ver SImportWeekMovProcurementFacility.checkAccountType) se suman los cargos y los abonos
     * de los renglones tal como van a la póliza (movimientos del portal e impuestos):
     * - la suma de los cargos, menos las retenciones, se lleva al abono de la caja (salida de caja);
     * - la suma de los abonos se lleva al cargo de la caja (entrada de caja).
     * Así los movimientos de efectivo (ítems DM001 a DM004) generan su contrapartida tanto si van al debe como al haber,
     * y la póliza queda cuadrada.
     *
     * @param oBatchWeekMovProcurementFacility
     * @param maWeekMovProcurementFacility Movimientos del portal y sus impuestos.
     */
    private ArrayList<SImportWeekMovProcurementFacility> generateCounterpart(
            SImportedBatchWeekMovProcurementFacility oBatchWeekMovProcurementFacility,
            ArrayList<SImportWeekMovProcurementFacility> maWeekMovProcurementFacility
    ) {
        ArrayList<SImportWeekMovProcurementFacility> maCounterpart = new ArrayList<>();
        int sortingPosition = 0;

        // Por categoría: [0] cargos (menos retenciones) y [1] abonos
        LinkedHashMap<String, double[]> totals = new LinkedHashMap<>();

        for (SImportWeekMovProcurementFacility otWeekProcurementFacility : maWeekMovProcurementFacility) {
            String category = otWeekProcurementFacility.checkAccountType().get(1);
            sortingPosition = otWeekProcurementFacility.mnSortingPosition;

            if (category == null || category.isEmpty()) {
                // Antes se ignoraban y la póliza quedaba descuadrada
                category = COUNTERPART_CATEGORY_OTHER;
            }

            double[] total = totals.computeIfAbsent(category, k -> new double[2]);

            if (otWeekProcurementFacility.getIsRetention1() || otWeekProcurementFacility.getIsRetention2()) {
                // La retención reduce lo que sale de caja por el movimiento del que procede
                total[0] -= otWeekProcurementFacility.Haber - otWeekProcurementFacility.Debe;
            }
            else {
                total[0] += otWeekProcurementFacility.getAccountingDebit();
                total[1] += otWeekProcurementFacility.Haber;
            }
        }

        if (totals.isEmpty()) {
            return maCounterpart;
        }

        SImportWeekMovProcurementFacility mov = getAccountByAccCash(oBatchWeekMovProcurementFacility.getMnCashHoldingIdCob(), oBatchWeekMovProcurementFacility.getMnCashHoldingIdEnt());

        if (mov == null) {
            Logger.getLogger(SDialogImportProcurementFacility.class.getName()).log(Level.SEVERE, "No se encontró la cuenta de caja para las contrapartidas de la semana {0}.", oBatchWeekMovProcurementFacility.getMnWeekNumebr());
            return maCounterpart;
        }

        int week = oBatchWeekMovProcurementFacility.getMnWeekNumebr();
        String facility = oBatchWeekMovProcurementFacility.getMsProcurementName();

        LinkedHashMap<String, String> concepts = new LinkedHashMap<>();
        concepts.put("caja_central", "EGRESOS CAJA CENTRAL " + facility + " X COMPRAS SEMANA " + week);
        concepts.put("salida_caja_compras", "EGRESOS CAJA " + facility + " X COMPRAS SEMANA " + week);
        concepts.put("salida_caja_gastos", "EGRESOS CAJA " + facility + " X GASTOS SEMANA " + week);
        concepts.put("salida_caja_deudores", "EGRESOS CAJA " + facility + " X DEUDORES SEMANA " + week);
        concepts.put("salida_caja_acreedores", "EGRESOS CAJA " + facility + " X ACREEDORES SEMANA " + week);
        concepts.put("entrada_caja_deudores", "INGRESOS CAJA " + facility + " X DEUDORES SEMANA " + week);
        concepts.put("entrada_caja_acreedor", "INGRESOS CAJA " + facility + " X ACREEDORES SEMANA " + week);
        concepts.put("caja_x", "CAJA X SEMANA " + week);
        concepts.put(COUNTERPART_CATEGORY_OTHER, "MOVIMIENTOS CAJA " + facility + " SEMANA " + week);

        // Mismo orden de siempre; al final, cualquier categoría no prevista
        ArrayList<String> categories = new ArrayList<>(concepts.keySet());
        for (String category : totals.keySet()) {
            if (!categories.contains(category)) {
                categories.add(category);
            }
        }

        for (String category : categories) {
            double[] total = totals.get(category);

            if (total == null) {
                continue;
            }

            double debits = SLibUtils.roundAmount(total[0]);
            double credits = SLibUtils.roundAmount(total[1]);
            String concept = concepts.getOrDefault(category, "CAJA " + facility + " SEMANA " + week);
            boolean both = debits != 0 && credits != 0;

            // Contrapartida de los cargos: abono a caja (si fuera negativo, cargo)
            if (debits != 0) {
                maCounterpart.add(createCounterpart(oBatchWeekMovProcurementFacility, mov, sortingPosition, category + "_H",
                        both ? concept + " (SALIDAS)" : concept,
                        debits < 0 ? -debits : 0, debits > 0 ? debits : 0));
            }

            // Contrapartida de los abonos: cargo a caja (si fuera negativo, abono)
            if (credits != 0) {
                maCounterpart.add(createCounterpart(oBatchWeekMovProcurementFacility, mov, sortingPosition, category + "_D",
                        both ? concept + " (ENTRADAS)" : concept,
                        credits > 0 ? credits : 0, credits < 0 ? -credits : 0));
            }
        }

        return maCounterpart;
    }

    /**
     * Crea un renglón de contrapartida.
     * @param batch Encabezado de la semana.
     * @param mov Renglón con la cuenta de caja (ver getAccountByAccCash).
     * @param sortingPosition
     * @param category Categoría de la contrapartida (también forma su clave de edición).
     * @param concept
     * @param debe
     * @param haber
     * @return
     */
    private SImportWeekMovProcurementFacility createCounterpart(final SImportedBatchWeekMovProcurementFacility batch, final SImportWeekMovProcurementFacility mov,
            final int sortingPosition, final String category, final String concept, final double debe, final double haber) {
        SImportWeekMovProcurementFacility counterpart = new SImportWeekMovProcurementFacility();

        counterpart.mnGeneratedType = SImportWeekMovProcurementFacility.GENERATED_COUNTERPART;
        counterpart.msGeneratedKey = "CP_" + category;
        counterpart.setMnFacilitySeasonWeekId(batch.getMnFacilitySeasonWeekId());
        counterpart.setMnSortingPosition(sortingPosition);
        counterpart.setDataAccount(mov.getDataAccount());
        counterpart.setDataAccountMajor(mov.getDataAccountMajor());
        counterpart.setCurrency(mov.getCurrency().Id, mov.getCurrency().Code, mov.getCurrency().Name);
        counterpart.setMovement_date(new Date());
        counterpart.setDataAccountCash(mov.getDataAccountCash());
        counterpart.setConcept(concept);
        counterpart.setDebe(debe);
        counterpart.setHaber(haber);
        counterpart.setDataBizPartner(mov.getDataBizPartner());

        // Valores vacíos para que el renglón se pueda mostrar y editar como un movimiento normal
        counterpart.setItem(0, "", "");
        counterpart.setItemAuxPurchaseExpense(0, "", "");
        counterpart.setTaxKeyTrans1(new int[] {});
        counterpart.setTaxKeyTrans2(new int[] {});
        counterpart.setTaxKeyTrans3(new int[] {});
        counterpart.setTaxKeyRetention1(new int[] {});
        counterpart.setTaxKeyRetention2(new int[] {});

        return counterpart;
    }
    
    /**
     * Metodo para obtener la cuenta contable mediante la cuenta de caja
     * @param id_cob 
     * @param id_ent 
     * @return  
     */
    public SImportWeekMovProcurementFacility getAccountByAccCash(int id_cob, int id_ent) {
        try {
            String sql;
            SClientInterface client = (SClientInterface) miClient;
            Statement statement = miClient.getSession().getStatement();
            SDataAccount oAccount = new SDataAccount();
            SDataAccount oAccountLedger = new SDataAccount();
            SDataBizPartner bp = new SDataBizPartner();
            
            SImportWeekMovProcurementFacility weekMov = new SImportWeekMovProcurementFacility();
            
            ObjectMapper mapper = new ObjectMapper();
            JsonNode config = mapper.readTree(SCfgUtils.getParamValue(miClient.getSession().getStatement(), SDataConstantsSys.CFG_PARAM_SWAP_SERVICES_AVO_CONFIG));
            String acc = SAuthJsonUtils.getValueOfElementAsText(config, SSwapConsts.CFG_OBJ_AVO_SRV_CFG_COUNTERPART, SSwapConsts.CFG_ATT_ACCOUNTING_ACCOUNT);
            
            if (acc.isEmpty()) {
                sql = "SELECT ac.id_cob, ac.id_acc_cash, e.ent, e.code, e.b_act, ac.b_del, ac.fid_acc, f_acc_usr(" + ((SDataParamsCompany) miClient.getSession().getConfigCompany()).getMaskAccount() + ", a.code) \n" +
                        "AS f_acc, cob.id_bpb, cob.bpb, a.acc, c.cur_key, c.id_cur, c.cur\n" +
                        "FROM fin_acc_cash AS ac \n" +
                        "INNER JOIN erp.cfgu_cob_ent AS e ON ac.id_cob = e.id_cob AND ac.id_acc_cash = e.id_ent \n" +
                        "INNER JOIN erp.bpsu_bpb AS cob ON ac.id_cob = cob.id_bpb \n" +
                        "INNER JOIN fin_acc AS a ON ac.fid_acc = a.id_acc \n" +
                        "INNER JOIN erp.cfgu_cur AS c ON ac.fid_cur = c.id_cur \n" +
                        "WHERE cob.fid_bp = " + client.getSessionXXX().getCurrentCompany().getPkCompanyId() +
                        " AND ac.fid_ct_acc_cash = " + SDataConstantsSys.FINS_CT_ACC_CASH_CASH + " AND ac.b_del = FALSE" +
                        " AND ac.id_acc_cash = " + id_ent +
                        " AND cob.id_bpb = " + id_cob + ";";

                ResultSet resultSet = statement.executeQuery(sql);
                
                if (!resultSet.next()) {
                    throw new Exception(SLibConstants.MSG_ERR_REG_FOUND_NOT);
                }

                weekMov.setCurrency(resultSet.getInt("id_cur"), resultSet.getString("cur_key"), resultSet.getString("cur"));

                oAccount.read(new String[] {resultSet.getString("fid_acc")}, statement);
            } else {
                String accountingAccount = SAuthJsonUtils.getValueOfElementAsText(config, SSwapConsts.CFG_OBJ_AVO_SRV_CFG_COUNTERPART, SSwapConsts.CFG_ATT_ACCOUNTING_ACCOUNT);
                String businessParter = SAuthJsonUtils.getValueOfElementAsText(config, SSwapConsts.CFG_OBJ_AVO_SRV_CFG_COUNTERPART, SSwapConsts.CFG_ATT_BUSINESS_PARTNER);
                
                oAccount.read(new String[] {accountingAccount}, statement);
                bp.read(new int[] { Integer.parseInt(businessParter) }, statement);
                weekMov.setDataBizPartner(bp);
                weekMov.setFiscal_id(bp.getFiscalId());
            }
            
            oAccount.getDbmsPkLedgerAccountIdXXX();
            oAccountLedger.read( new String[] { oAccount.getDbmsPkLedgerAccountIdXXX() }, statement);
            
            weekMov.setDataAccount(oAccount);
            weekMov.setDataAccountMajor(oAccountLedger);

            int[] pkAccountCash = new int[] { id_cob, id_ent };
            SDataAccountCash moDataAccountCash = (SDataAccountCash) SDataUtilities.readRegistry(client, SDataConstants.FIN_ACC_CASH, pkAccountCash, SLibConstants.EXEC_MODE_SILENT);
            
            weekMov.setDataAccountCash(moDataAccountCash);
            
            return weekMov;
        } catch (SQLException ex) {
            Logger.getLogger(SDialogImportProcurementFacility.class.getName()).log(Level.SEVERE, null, ex);
        } catch (Exception ex) {
            Logger.getLogger(SDialogImportProcurementFacility.class.getName()).log(Level.SEVERE, null, ex);
        }
        
        return null;
    }
    
    /**
     * Metodo para abrir la póliza de la semana
     */
    public void openRecord() {
        SImportProcurementFacility oProcurement = getSelectedProcurementFacility();
        
        if (oProcurement != null) {
            if (oProcurement.moRecord != null) {
                SClientInterface client = (SClientInterface) miClient;
                SFormRecord formRecord = new SFormRecord(client);
                formRecord.setValue(SLibConstants.VALUE_READ_ONLY, true);
                formRecord.formRefreshCatalogues();
                formRecord.formReset();
                formRecord.setRegistry(SDataUtilities.readRegistry((SClientInterface) miClient, SDataConstants.FIN_REC, oProcurement.moRecord.getPrimaryKey(), SLibConstants.EXEC_MODE_VERBOSE));
                formRecord.setFormVisible(true);
            }
        }
    }
    
    /**
     * Arma el detalle de por qué no se guardó la póliza: el error de la póliza y el de la partida que falló.
     * SDataRecord / SDataRecordEntry solo imprimen la excepción en consola, aquí se recupera lo que dejaron registrado.
     * @param record Póliza que no se pudo guardar.
     * @return Detalle (vacío si no hay información).
     */
    private static String composeRecordSaveError(final SDataRecord record) {
        StringBuilder detail = new StringBuilder();

        if (record.getDbmsError() != null && !record.getDbmsError().trim().isEmpty()) {
            detail.append("\nPóliza: ").append(record.getDbmsError().trim());
        }

        for (SDataRecordEntry entry : record.getDbmsRecordEntries()) {
            if (entry.getLastDbActionResult() == SLibConstants.DB_ACTION_SAVE_ERROR) {
                detail.append("\nPartida #").append(entry.getSortingPosition())
                        .append(" (cuenta ").append(entry.getFkAccountIdXXX())
                        .append(", concepto '").append(entry.getConcept()).append("')");

                if (entry.getDbmsError() != null && !entry.getDbmsError().trim().isEmpty()) {
                    detail.append(": ").append(entry.getDbmsError().trim());
                }
                else {
                    detail.append(": revisar el detalle en la bitácora ([erp.mfin.data.SDataRecordEntry]).");
                }
            }
        }

        return detail.toString();
    }

    /**
     * Genera los renglones de impuestos (traslados 1, 2 y 3; retenciones 1 y 2) de un movimiento.
     * No depende de qué impuesto esté en cada posición: el concepto y la cuenta salen del impuesto seleccionado,
     * y si su tasa es 0 (p. ej., tasa 0% o exento) el renglón lleva la base gravable.
     * @param oWeekMovProcurementFacility Movimiento base.
     * @return Renglones de impuestos del movimiento.
     */
    public ArrayList<SImportWeekMovProcurementFacility> generateTax(SImportWeekMovProcurementFacility oWeekMovProcurementFacility) {
        ArrayList<SImportWeekMovProcurementFacility> maTaxes = new ArrayList<>();
        SImportWeekMovProcurementFacility base = oWeekMovProcurementFacility;

        addTransferredTax(maTaxes, base, 1, base.getTaxKeyTrans1(), base.getTaxTrans1(), base.getTaxableBaseTrans1());
        addTransferredTax(maTaxes, base, 2, base.getTaxKeyTrans2(), base.getTaxTrans2(), base.getTaxableBaseTrans2());
        addTransferredTax(maTaxes, base, 3, base.getTaxKeyTrans3(), base.getTaxTrans3(), base.getTaxableBaseTrans3());
        addRetainedTax(maTaxes, base, 1, base.getTaxKeyRetention1(), base.getRetention1());
        addRetainedTax(maTaxes, base, 2, base.getTaxKeyRetention2(), base.getRetention2());

        return maTaxes;
    }

    /**
     * Agrega el renglón de un impuesto trasladado, si tiene impuesto o base gravable.
     * @param taxes Renglones generados.
     * @param base Movimiento base.
     * @param slot Posición del traslado (1, 2 o 3).
     * @param taxKey Llave del impuesto seleccionado.
     * @param tax Importe del traslado.
     * @param taxableBase Base gravable.
     */
    private void addTransferredTax(final ArrayList<SImportWeekMovProcurementFacility> taxes, final SImportWeekMovProcurementFacility base,
            final int slot, final int[] taxKey, final double tax, final double taxableBase) {
        if (tax <= 0 && taxableBase <= 0) {
            return;
        }

        SImportWeekMovProcurementFacility oMov = new SImportWeekMovProcurementFacility(base);
        String taxName = getTaxCatalog().getTaxName(taxKey, "Traslado " + slot);

        boolean zeroRate = getTaxCatalog().isZeroRate(taxKey);

        // Impuesto con tasa 0 (o sin importe de traslado): el renglón lleva la base gravable
        oMov.setDebe(zeroRate || tax == 0 ? taxableBase : tax);
        oMov.setConcept(composeTaxConcept(taxName.toUpperCase(), base.getConcept()));

        if (!zeroRate) {
            setTaxAccount(oMov, taxKey, taxName);
        }
        // Impuesto con tasa 0 (tasa 0% o exento): conserva la cuenta contable y la cuenta de mayor del movimiento origen (copiadas de base)
        clearTaxRow(oMov);

        if (zeroRate) {
            // Tasa 0% o exento: el renglón es prácticamente una copia del movimiento origen,
            // con su cuenta contable (ya copiada), su centro de costo y su asociado de negocios (si lo tiene)
            if (base.getCost_center() != null) {
                oMov.setCost_center(base.getCost_center().Id, base.getCost_center().Code, base.getCost_center().Name);
            }
            oMov.setDataCostCenter(base.getDataCostCenter());
            oMov.setDataBizPartner(base.getDataBizPartner());
        }

        // Todos los traslados llevan el RFC ocasional, el mismo que se manda a la póliza (OccasionalFiscalId); va después del asociado, que sobrescribe Fiscal_id
        String occasionalFiscalId = oMov.getOccasionalFiscalId();
        oMov.setFiscal_id(occasionalFiscalId != null && !occasionalFiscalId.isEmpty() ? occasionalFiscalId : SImportWeekMovProcurementFacility.OCASSIONAL_FISCAL_ID);
        oMov.setRetention1(0);
        oMov.setRetention2(0);
        oMov.setIsTrans1(slot == 1);
        oMov.setIsTrans2(slot == 2);
        oMov.setIsTrans3(slot == 3);
        oMov.setIsRetention1(false);
        oMov.setIsRetention2(false);
        markGeneratedTax(oMov, "TRANS" + slot, base);
        taxes.add(oMov);
    }

    /**
     * Agrega el renglón de un impuesto retenido, si tiene importe.
     * El renglón conserva el importe de su retención (se muestra en su campo de la forma de edición) y la otra retención en 0.
     * @param taxes Renglones generados.
     * @param base Movimiento base.
     * @param slot Posición de la retención (1 o 2).
     * @param taxKey Llave del impuesto seleccionado.
     * @param amount Importe retenido.
     */
    private void addRetainedTax(final ArrayList<SImportWeekMovProcurementFacility> taxes, final SImportWeekMovProcurementFacility base,
            final int slot, final int[] taxKey, final double amount) {
        if (amount <= 0) {
            return;
        }

        SImportWeekMovProcurementFacility oMov = new SImportWeekMovProcurementFacility(base);
        String taxName = getTaxCatalog().getTaxName(taxKey, "Retención " + slot);

        oMov.setDebe(0);
        oMov.setHaber(amount);
        oMov.setConcept(composeTaxConcept(taxName.toUpperCase(), base.getConcept()));
        setTaxAccount(oMov, taxKey, taxName);
        clearTaxRow(oMov);
        oMov.setRetention1(slot == 1 ? amount : 0);
        oMov.setRetention2(slot == 2 ? amount : 0);
        oMov.setIsTrans1(false);
        oMov.setIsTrans2(false);
        oMov.setIsTrans3(false);
        oMov.setIsRetention1(slot == 1);
        oMov.setIsRetention2(slot == 2);
        markGeneratedTax(oMov, "RET" + slot, base);
        taxes.add(oMov);
    }

    /**
     * Quita del renglón de impuesto los datos que solo aplican al movimiento base.
     */
    private static void clearTaxRow(final SImportWeekMovProcurementFacility oMov) {
        oMov.setItem(0, "", "");
        oMov.setItemAuxPurchaseExpense(0, "", "");
        oMov.setCost_center(0, "", "");
        oMov.setDataCostCenter(null);
        oMov.setReference("");
        // Los renglones de impuestos no llevan asociado de negocios ni RFC
        oMov.setDataBizPartner(null);
        oMov.setFiscal_id("");
    }

    /**
     * Marca el renglón como impuesto generado, con una clave estable (posición del impuesto + movimiento base) para conservar sus ediciones.
     */
    private static void markGeneratedTax(final SImportWeekMovProcurementFacility oMov, final String kind, final SImportWeekMovProcurementFacility base) {
        oMov.mnGeneratedType = SImportWeekMovProcurementFacility.GENERATED_TAX;
        oMov.msGeneratedKey = kind + "_" + base.Id;
    }

    private SWeekTaxCatalog getTaxCatalog() {
        if (moTaxCatalog == null) {
            moTaxCatalog = new SWeekTaxCatalog(miClient.getSession().getStatement());
        }
        return moTaxCatalog;
    }

    /**
     * Concepto de un renglón de impuesto: etiqueta del impuesto + concepto del movimiento del que procede.
     * Ejemplo: "IVA 0% - COMPRA DE AGUACATE".
     * @param taxLabel Etiqueta del impuesto.
     * @param baseConcept Concepto del movimiento base.
     * @return
     */
    private static String composeTaxConcept(final String taxLabel, final String baseConcept) {
        return taxLabel + (baseConcept == null || baseConcept.trim().isEmpty() ? "" : " - " + baseConcept.trim());
    }
}