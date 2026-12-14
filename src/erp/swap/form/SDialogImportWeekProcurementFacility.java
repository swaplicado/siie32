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
import erp.lib.SLibConstants;
import erp.mcfg.data.SCfgUtils;
import erp.mod.SModConsts;
import erp.mod.cfg.db.SDbFunctionalSubArea;
import erp.mod.cfg.utils.SAuthJsonUtils;
import erp.mtrn.form.SDialogDpsFinder;
import erp.swap.SHttpConsts;
import erp.swap.SHttpStatusCodeException;
import erp.swap.SSwapConsts;
import erp.swap.model.SImportedCRP;
import erp.swap.utils.SExportUtils;
import erp.swap.utils.SImportUtils;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Vector;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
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

/**
 * Importación de movimientos de gastos de bodega.
 *
 * @author Adrián Avilés
 */
public class SDialogImportWeekProcurementFacility extends SBeanFormDialog implements ActionListener, ListSelectionListener {
    
    public static final int FORM_TYPE_WEEK_PROCUREMENT_FACILITY = 1;

    protected String msCompanyName;
    protected int mnShowingDocsMode;
    protected SGridPaneForm moImportationsGrid;
    protected SDialogDpsFinder moDialogDpsFinder;
    protected ArrayList<SImportWeekMovProcurementFacility> maImportedDocuments;
    protected ArrayList<SImportedCRP> maCRPs;
    protected ArrayList<SDbFunctionalSubArea> maFunctionalSubAreas;
    protected String msUserFunctionalSubAreaCodes;
    protected String msSyncUrlRetrieveByMonth;
    protected String msSyncUrlRetrieveByWeek;
    protected String msSyncUrlDownload;
    protected int mnSyncLimit;
    protected PreparedStatement moPrepStatToCountImports;
    protected PreparedStatement moPrepStatToGetDpsKeyByDocData;
    protected JLabel jlStatus;
    protected boolean mbAllowLinkGreaterInvoices;
    protected boolean mbDocumentsBeingUpdated;
    protected boolean mbExportPaymentRequests;
    protected String sAmeToken;
    protected SImportProcurementFacility oProcurementFacility;
    private SFormEditWeekProcurementFacility moForm;
    protected ArrayList<SImportAccountingAccount> maImportedAccountingaccount;
    protected ArrayList<SImportCostCenter> maImportedCostCenter;
    protected ArrayList<SImportItems> maImportedItems;
    protected List<Integer> smaEdited = new ArrayList<>();
    protected int mnAccountingTypeId;
    double totDebe = 0.0;
    double totHaber = 0.0;
    double totKilos = 0.0;

    /** Pantalla de bodegas: genera los renglones de impuestos y contrapartidas y guarda sus ediciones. */
    private final SDialogImportProcurementFacility moParent;
    /** Encabezado de la semana (caja, bodega, número de semana), necesario para las contrapartidas. */
    private SImportedBatchWeekMovProcurementFacility moBatchHeader;
    /**
     * Movimientos que vienen del portal, sin renglones generados.
     * maImportedDocuments es lo que se muestra: cada movimiento seguido de sus impuestos, y al final las contrapartidas.
     */
    private ArrayList<SImportWeekMovProcurementFacility> maBaseDocuments = new ArrayList<>();
    /**
     * Ediciones de renglones generados (impuestos, retenciones y contrapartidas) aún no guardadas, por clave de renglón.
     * Se pasan a la pantalla de bodegas solo al guardar; si se cancela, se descartan.
     */
    private final LinkedHashMap<String, SImportWeekMovProcurementFacility> moPendingGeneratedEdits = new LinkedHashMap<>();

    /**
     * Creates new form SDialogImportDocuments
     *
     * @param client GUI client.
     * @param formSubtype
     * @param title
     * @param ameToken
     * @param parent Pantalla de bodegas que abre este diálogo.
     * @param procurementFacility
     * @param importedAccountingaccount
     * @param importedCostCenter
     * @param importedItems
     */
    public SDialogImportWeekProcurementFacility(
            SGuiClient client, 
            final int formSubtype, 
            String title, 
            String ameToken,
            SDialogImportProcurementFacility parent,
            SImportProcurementFacility procurementFacility,
            ArrayList<SImportAccountingAccount> importedAccountingaccount,
            ArrayList<SImportCostCenter> importedCostCenter,
            ArrayList<SImportItems> importedItems
    ) {
        setFormSettings(client, SGuiConsts.BEAN_FORM_EDIT, SModConsts.CFGX_SWAP_IMP_AVO_WEEKS_MOVEMENTS, formSubtype, title);
        moParent = parent;
        oProcurementFacility = procurementFacility;
        sAmeToken = ameToken;
        maImportedAccountingaccount = importedAccountingaccount;
        maImportedCostCenter = importedCostCenter;
        maImportedItems = importedItems;
        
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
        jpDownloadE = new javax.swing.JPanel();
        jpDownloadE1 = new javax.swing.JPanel();
        jLabel11 = new javax.swing.JLabel();
        jLabel12 = new javax.swing.JLabel();
        jpDownloadE2 = new javax.swing.JPanel();
        jLabel21 = new javax.swing.JLabel();
        jLabel22 = new javax.swing.JLabel();
        jLabel2b3 = new javax.swing.JLabel();
        jpDownloadE3 = new javax.swing.JPanel();
        jLabel3b1 = new javax.swing.JLabel();
        jLabel31 = new javax.swing.JLabel();
        jLabel32 = new javax.swing.JLabel();
        jLabel3b3 = new javax.swing.JLabel();
        jpDownloadW4 = new javax.swing.JPanel();
        jpDownloadE4 = new javax.swing.JPanel();
        jLabel33 = new javax.swing.JLabel();
        jlprocurement = new javax.swing.JLabel();
        jtfProcurement = new javax.swing.JTextField();
        jLabel2b5 = new javax.swing.JLabel();
        jpDownloadE5 = new javax.swing.JPanel();
        jLabel34 = new javax.swing.JLabel();
        jlWeek = new javax.swing.JLabel();
        jtfWeek = new javax.swing.JTextField();
        jLabel2b6 = new javax.swing.JLabel();
        jpDownloadW5 = new javax.swing.JPanel();
        jpDownloadE6 = new javax.swing.JPanel();
        jLabel35 = new javax.swing.JLabel();
        jlprocurement1 = new javax.swing.JLabel();
        jtfHeadProcurement = new javax.swing.JTextField();
        jpDownloadE7 = new javax.swing.JPanel();
        jLabel36 = new javax.swing.JLabel();
        jlWeek1 = new javax.swing.JLabel();
        jtfHeadWeek = new javax.swing.JTextField();
        jpDownloadE8 = new javax.swing.JPanel();
        jLabel37 = new javax.swing.JLabel();
        jlTotDebe = new javax.swing.JLabel();
        jtfTotDebe = new javax.swing.JTextField();
        jpDownloadE9 = new javax.swing.JPanel();
        jLabel38 = new javax.swing.JLabel();
        jlTotHaber = new javax.swing.JLabel();
        jtfTotHaber = new javax.swing.JTextField();
        jpDownloadE10 = new javax.swing.JPanel();
        jLabel39 = new javax.swing.JLabel();
        jlTotKilos = new javax.swing.JLabel();
        jtfTotKilos = new javax.swing.JTextField();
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
        jpProcessingN1 = new javax.swing.JPanel();
        jpProcessingN2 = new javax.swing.JPanel();
        jpProcessingN4 = new javax.swing.JPanel();
        jpProcessingN5 = new javax.swing.JPanel();
        jpProcessingN6 = new javax.swing.JPanel();
        jpProcessingN7 = new javax.swing.JPanel();
        jpProcessingN8 = new javax.swing.JPanel();
        jpProcessingN9 = new javax.swing.JPanel();
        jpProcessingN10 = new javax.swing.JPanel();
        jpProcessingN11 = new javax.swing.JPanel();
        jpProcessingN12 = new javax.swing.JPanel();
        jpProcessingN13 = new javax.swing.JPanel();
        jpProcessingN14 = new javax.swing.JPanel();
        jpProcessingN15 = new javax.swing.JPanel();
        jpProcessingN16 = new javax.swing.JPanel();
        jpProcessingN17 = new javax.swing.JPanel();
        jpProcessingN18 = new javax.swing.JPanel();
        jpProcessingN19 = new javax.swing.JPanel();
        jpProcessingN20 = new javax.swing.JPanel();
        jpProcessingN3 = new javax.swing.JPanel();
        jpProcessingN37 = new javax.swing.JPanel();
        jbOpenProcurementFacility = new javax.swing.JButton();
        jpProcessingN21 = new javax.swing.JPanel();
        jlAccountingAccount = new javax.swing.JLabel();
        jpProcessingN22 = new javax.swing.JPanel();
        jtfAccountingAccount = new javax.swing.JTextField();
        jpProcessingN23 = new javax.swing.JPanel();
        jlDebe = new javax.swing.JLabel();
        jpProcessingN24 = new javax.swing.JPanel();
        jtfDebe = new javax.swing.JTextField();
        jpProcessingN25 = new javax.swing.JPanel();
        jlHaber = new javax.swing.JLabel();
        jpProcessingN26 = new javax.swing.JPanel();
        jtfHaber = new javax.swing.JTextField();
        jpProcessingN27 = new javax.swing.JPanel();
        jlItem = new javax.swing.JLabel();
        jpProcessingN28 = new javax.swing.JPanel();
        jtfItem = new javax.swing.JTextField();
        jpProcessingN29 = new javax.swing.JPanel();
        jlEntity = new javax.swing.JLabel();
        jpProcessingN30 = new javax.swing.JPanel();
        jtfEntity = new javax.swing.JTextField();
        jpProcessingN31 = new javax.swing.JPanel();
        jlTaxTrans1 = new javax.swing.JLabel();
        jpProcessingN32 = new javax.swing.JPanel();
        jtfTaxTrans1 = new javax.swing.JTextField();
        jpProcessingN33 = new javax.swing.JPanel();
        jlSubTotalTrans1 = new javax.swing.JLabel();
        jpProcessingN34 = new javax.swing.JPanel();
        jtfSubTotalTrans1 = new javax.swing.JTextField();
        jpProcessingN35 = new javax.swing.JPanel();
        jlSubTotalTrans2 = new javax.swing.JLabel();
        jpProcessingN36 = new javax.swing.JPanel();
        jtfSubTotalTrans2 = new javax.swing.JTextField();

        setPreferredSize(new java.awt.Dimension(1024, 620));
        addWindowListener(new java.awt.event.WindowAdapter() {
            public void windowActivated(java.awt.event.WindowEvent evt) {
                formWindowActivated(evt);
            }
        });

        jpDownload.setBorder(javax.swing.BorderFactory.createTitledBorder("Movimientos de bodega por semana"));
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

        jpDownload.add(jpDownloadW, java.awt.BorderLayout.WEST);

        jpDownloadE.setPreferredSize(new java.awt.Dimension(270, 71));
        jpDownloadE.setLayout(new java.awt.GridLayout(3, 1, 0, 1));

        jpDownloadE1.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 5, 0));

        jLabel11.setPreferredSize(new java.awt.Dimension(5, 23));
        jpDownloadE1.add(jLabel11);

        jLabel12.setPreferredSize(new java.awt.Dimension(5, 23));
        jpDownloadE1.add(jLabel12);

        jpDownloadE.add(jpDownloadE1);

        jpDownloadE2.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 5, 0));

        jLabel21.setPreferredSize(new java.awt.Dimension(5, 23));
        jpDownloadE2.add(jLabel21);

        jLabel22.setPreferredSize(new java.awt.Dimension(5, 23));
        jpDownloadE2.add(jLabel22);

        jLabel2b3.setPreferredSize(new java.awt.Dimension(150, 23));
        jpDownloadE2.add(jLabel2b3);

        jpDownloadE.add(jpDownloadE2);

        jpDownloadE3.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 5, 0));

        jLabel3b1.setPreferredSize(new java.awt.Dimension(150, 23));
        jpDownloadE3.add(jLabel3b1);

        jLabel31.setPreferredSize(new java.awt.Dimension(5, 23));
        jpDownloadE3.add(jLabel31);

        jLabel32.setPreferredSize(new java.awt.Dimension(5, 23));
        jpDownloadE3.add(jLabel32);

        jLabel3b3.setPreferredSize(new java.awt.Dimension(150, 23));
        jpDownloadE3.add(jLabel3b3);

        jpDownloadE.add(jpDownloadE3);

        jpDownload.add(jpDownloadE, java.awt.BorderLayout.EAST);

        jpDownloadW4.setPreferredSize(new java.awt.Dimension(500, 23));
        jpDownloadW4.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jpDownloadE4.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 5, 0));

        jLabel33.setPreferredSize(new java.awt.Dimension(5, 23));
        jpDownloadE4.add(jLabel33);

        jlprocurement.setText("Bodega:");
        jlprocurement.setPreferredSize(new java.awt.Dimension(75, 21));
        jpDownloadE4.add(jlprocurement);

        jtfProcurement.setEditable(false);
        jtfProcurement.setText("Bodega");
        jtfProcurement.setToolTipText("Usuario actual");
        jtfProcurement.setFocusable(false);
        jtfProcurement.setPreferredSize(new java.awt.Dimension(103, 21));
        jpDownloadE4.add(jtfProcurement);

        jLabel2b5.setPreferredSize(new java.awt.Dimension(150, 23));
        jpDownloadE4.add(jLabel2b5);

        jpDownloadW4.add(jpDownloadE4);

        jpDownloadE5.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 5, 0));

        jLabel34.setPreferredSize(new java.awt.Dimension(5, 23));
        jpDownloadE5.add(jLabel34);

        jlWeek.setText("Semana:");
        jlWeek.setPreferredSize(new java.awt.Dimension(75, 21));
        jpDownloadE5.add(jlWeek);

        jtfWeek.setEditable(false);
        jtfWeek.setText("Semana");
        jtfWeek.setToolTipText("Usuario actual");
        jtfWeek.setFocusable(false);
        jtfWeek.setPreferredSize(new java.awt.Dimension(103, 21));
        jpDownloadE5.add(jtfWeek);

        jLabel2b6.setPreferredSize(new java.awt.Dimension(150, 23));
        jpDownloadE5.add(jLabel2b6);

        jpDownloadW4.add(jpDownloadE5);

        jpDownload.add(jpDownloadW4, java.awt.BorderLayout.CENTER);

        jpDownloadW5.setPreferredSize(new java.awt.Dimension(500, 23));
        jpDownloadW5.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jpDownloadE6.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 5, 0));

        jLabel35.setPreferredSize(new java.awt.Dimension(5, 23));
        jpDownloadE6.add(jLabel35);

        jlprocurement1.setText("Bodega:");
        jlprocurement1.setPreferredSize(new java.awt.Dimension(75, 21));
        jpDownloadE6.add(jlprocurement1);

        jtfHeadProcurement.setEditable(false);
        jtfHeadProcurement.setText("Bodega");
        jtfHeadProcurement.setToolTipText("Usuario actual");
        jtfHeadProcurement.setFocusable(false);
        jtfHeadProcurement.setPreferredSize(new java.awt.Dimension(150, 21));
        jpDownloadE6.add(jtfHeadProcurement);

        jpDownloadW5.add(jpDownloadE6);

        jpDownloadE7.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 5, 0));

        jLabel36.setPreferredSize(new java.awt.Dimension(5, 23));
        jpDownloadE7.add(jLabel36);

        jlWeek1.setText("Semana:");
        jlWeek1.setPreferredSize(new java.awt.Dimension(75, 21));
        jpDownloadE7.add(jlWeek1);

        jtfHeadWeek.setEditable(false);
        jtfHeadWeek.setText("Semana");
        jtfHeadWeek.setToolTipText("Usuario actual");
        jtfHeadWeek.setFocusable(false);
        jtfHeadWeek.setPreferredSize(new java.awt.Dimension(150, 21));
        jpDownloadE7.add(jtfHeadWeek);

        jpDownloadW5.add(jpDownloadE7);

        jpDownloadE8.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 5, 0));

        jLabel37.setPreferredSize(new java.awt.Dimension(5, 23));
        jpDownloadE8.add(jLabel37);

        jlTotDebe.setText("Total Debe:");
        jlTotDebe.setPreferredSize(new java.awt.Dimension(75, 21));
        jpDownloadE8.add(jlTotDebe);

        jtfTotDebe.setEditable(false);
        jtfTotDebe.setText("Debe");
        jtfTotDebe.setToolTipText("Usuario actual");
        jtfTotDebe.setFocusable(false);
        jtfTotDebe.setPreferredSize(new java.awt.Dimension(150, 21));
        jpDownloadE8.add(jtfTotDebe);

        jpDownloadW5.add(jpDownloadE8);

        jpDownloadE9.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 5, 0));

        jLabel38.setPreferredSize(new java.awt.Dimension(5, 23));
        jpDownloadE9.add(jLabel38);

        jlTotHaber.setText("Total Haber:");
        jlTotHaber.setPreferredSize(new java.awt.Dimension(75, 21));
        jpDownloadE9.add(jlTotHaber);

        jtfTotHaber.setEditable(false);
        jtfTotHaber.setText("Haber");
        jtfTotHaber.setToolTipText("Usuario actual");
        jtfTotHaber.setFocusable(false);
        jtfTotHaber.setPreferredSize(new java.awt.Dimension(150, 21));
        jtfTotHaber.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jtfTotHaberActionPerformed(evt);
            }
        });
        jpDownloadE9.add(jtfTotHaber);

        jpDownloadW5.add(jpDownloadE9);

        jpDownloadE10.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 5, 0));

        jLabel39.setPreferredSize(new java.awt.Dimension(5, 23));
        jpDownloadE10.add(jLabel39);

        jlTotKilos.setText("Total Kilos:");
        jlTotKilos.setPreferredSize(new java.awt.Dimension(75, 21));
        jpDownloadE10.add(jlTotKilos);

        jtfTotKilos.setEditable(false);
        jtfTotKilos.setText("Kilos");
        jtfTotKilos.setFocusable(false);
        jtfTotKilos.setPreferredSize(new java.awt.Dimension(150, 21));
        jpDownloadE10.add(jtfTotKilos);

        jpDownloadW5.add(jpDownloadE10);

        jpDownload.add(jpDownloadW5, java.awt.BorderLayout.CENTER);

        getContentPane().add(jpDownload, java.awt.BorderLayout.NORTH);
        jpDownload.getAccessibleContext().setAccessibleName("Búsqueda de  autorizadas:");

        jpDocuments.setBorder(javax.swing.BorderFactory.createTitledBorder("Movimientos de la semana"));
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

        jpProcessingN1.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));
        jpProcessingN.add(jpProcessingN1);

        jpProcessingN2.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));
        jpProcessingN.add(jpProcessingN2);

        jpProcessingN4.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));
        jpProcessingN.add(jpProcessingN4);

        jpProcessingN5.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));
        jpProcessingN.add(jpProcessingN5);

        jpProcessingN6.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));
        jpProcessingN.add(jpProcessingN6);

        jpProcessingN7.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));
        jpProcessingN.add(jpProcessingN7);

        jpProcessingN8.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));
        jpProcessingN.add(jpProcessingN8);

        jpProcessingN9.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));
        jpProcessingN.add(jpProcessingN9);

        jpProcessingN10.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));
        jpProcessingN.add(jpProcessingN10);

        jpProcessingN11.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));
        jpProcessingN.add(jpProcessingN11);

        jpProcessingN12.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));
        jpProcessingN.add(jpProcessingN12);

        jpProcessingN13.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));
        jpProcessingN.add(jpProcessingN13);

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

        jpProcessingN3.setLayout(new java.awt.GridLayout(20, 1, 0, 1));

        jpProcessingN37.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jbOpenProcurementFacility.setText("Modificar");
        jbOpenProcurementFacility.setMargin(new java.awt.Insets(2, 2, 2, 2));
        jbOpenProcurementFacility.setPreferredSize(new java.awt.Dimension(150, 23));
        jpProcessingN37.add(jbOpenProcurementFacility);

        jpProcessingN3.add(jpProcessingN37);

        jpProcessingN21.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jlAccountingAccount.setText("Cuenta contable:");
        jlAccountingAccount.setPreferredSize(new java.awt.Dimension(150, 23));
        jpProcessingN21.add(jlAccountingAccount);

        jpProcessingN3.add(jpProcessingN21);

        jpProcessingN22.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jtfAccountingAccount.setEditable(false);
        jtfAccountingAccount.setToolTipText("");
        jtfAccountingAccount.setFocusable(false);
        jtfAccountingAccount.setPreferredSize(new java.awt.Dimension(150, 23));
        jtfAccountingAccount.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jtfAccountingAccountActionPerformed(evt);
            }
        });
        jpProcessingN22.add(jtfAccountingAccount);

        jpProcessingN3.add(jpProcessingN22);

        jpProcessingN23.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jlDebe.setText("Debe:");
        jlDebe.setPreferredSize(new java.awt.Dimension(150, 23));
        jpProcessingN23.add(jlDebe);

        jpProcessingN3.add(jpProcessingN23);

        jpProcessingN24.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jtfDebe.setEditable(false);
        jtfDebe.setToolTipText("");
        jtfDebe.setFocusable(false);
        jtfDebe.setPreferredSize(new java.awt.Dimension(150, 23));
        jpProcessingN24.add(jtfDebe);

        jpProcessingN3.add(jpProcessingN24);

        jpProcessingN25.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jlHaber.setText("Haber:");
        jlHaber.setPreferredSize(new java.awt.Dimension(150, 23));
        jpProcessingN25.add(jlHaber);

        jpProcessingN3.add(jpProcessingN25);

        jpProcessingN26.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jtfHaber.setEditable(false);
        jtfHaber.setToolTipText("");
        jtfHaber.setFocusable(false);
        jtfHaber.setPreferredSize(new java.awt.Dimension(150, 23));
        jpProcessingN26.add(jtfHaber);

        jpProcessingN3.add(jpProcessingN26);

        jpProcessingN27.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jlItem.setText("Item:");
        jlItem.setPreferredSize(new java.awt.Dimension(150, 23));
        jpProcessingN27.add(jlItem);

        jpProcessingN3.add(jpProcessingN27);

        jpProcessingN28.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jtfItem.setEditable(false);
        jtfItem.setToolTipText("");
        jtfItem.setFocusable(false);
        jtfItem.setPreferredSize(new java.awt.Dimension(150, 23));
        jpProcessingN28.add(jtfItem);

        jpProcessingN3.add(jpProcessingN28);

        jpProcessingN29.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jlEntity.setText("Cuenta dinero:*");
        jlEntity.setPreferredSize(new java.awt.Dimension(150, 23));
        jpProcessingN29.add(jlEntity);

        jpProcessingN3.add(jpProcessingN29);

        jpProcessingN30.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jtfEntity.setEditable(false);
        jtfEntity.setToolTipText("");
        jtfEntity.setFocusable(false);
        jtfEntity.setPreferredSize(new java.awt.Dimension(150, 23));
        jpProcessingN30.add(jtfEntity);

        jpProcessingN3.add(jpProcessingN30);

        jpProcessingN31.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jlTaxTrans1.setText("Traslado 1:");
        jlTaxTrans1.setPreferredSize(new java.awt.Dimension(150, 23));
        jpProcessingN31.add(jlTaxTrans1);

        jpProcessingN3.add(jpProcessingN31);

        jpProcessingN32.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jtfTaxTrans1.setEditable(false);
        jtfTaxTrans1.setToolTipText("");
        jtfTaxTrans1.setFocusable(false);
        jtfTaxTrans1.setPreferredSize(new java.awt.Dimension(150, 23));
        jpProcessingN32.add(jtfTaxTrans1);

        jpProcessingN3.add(jpProcessingN32);

        jpProcessingN33.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jlSubTotalTrans1.setText("Subtotal traslado 1:");
        jlSubTotalTrans1.setPreferredSize(new java.awt.Dimension(150, 23));
        jpProcessingN33.add(jlSubTotalTrans1);

        jpProcessingN3.add(jpProcessingN33);

        jpProcessingN34.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jtfSubTotalTrans1.setEditable(false);
        jtfSubTotalTrans1.setToolTipText("");
        jtfSubTotalTrans1.setFocusable(false);
        jtfSubTotalTrans1.setPreferredSize(new java.awt.Dimension(150, 23));
        jtfSubTotalTrans1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jtfSubTotalTrans1ActionPerformed(evt);
            }
        });
        jpProcessingN34.add(jtfSubTotalTrans1);

        jpProcessingN3.add(jpProcessingN34);

        jpProcessingN35.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jlSubTotalTrans2.setText("Subtotal traslado 2:");
        jlSubTotalTrans2.setPreferredSize(new java.awt.Dimension(150, 23));
        jpProcessingN35.add(jlSubTotalTrans2);

        jpProcessingN3.add(jpProcessingN35);

        jpProcessingN36.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 5, 0));

        jtfSubTotalTrans2.setEditable(false);
        jtfSubTotalTrans2.setToolTipText("");
        jtfSubTotalTrans2.setFocusable(false);
        jtfSubTotalTrans2.setPreferredSize(new java.awt.Dimension(150, 23));
        jpProcessingN36.add(jtfSubTotalTrans2);

        jpProcessingN3.add(jpProcessingN36);

        jpDocumentsProcessing.add(jpProcessingN3, java.awt.BorderLayout.NORTH);

        jpDocuments.add(jpDocumentsProcessing, java.awt.BorderLayout.EAST);

        getContentPane().add(jpDocuments, java.awt.BorderLayout.CENTER);
        jpDocuments.getAccessibleContext().setAccessibleDescription("");
    }// </editor-fold>//GEN-END:initComponents

    private void formWindowActivated(java.awt.event.WindowEvent evt) {//GEN-FIRST:event_formWindowActivated
        windowActivated();
    }//GEN-LAST:event_formWindowActivated

    private void jtfAccountingAccountActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jtfAccountingAccountActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_jtfAccountingAccountActionPerformed

    private void jtfSubTotalTrans1ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jtfSubTotalTrans1ActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_jtfSubTotalTrans1ActionPerformed

    private void jtfTotHaberActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jtfTotHaberActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_jtfTotHaberActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.ButtonGroup bgDocMode;
    private javax.swing.ButtonGroup bgSearchBy;
    private javax.swing.JLabel jLabel11;
    private javax.swing.JLabel jLabel12;
    private javax.swing.JLabel jLabel21;
    private javax.swing.JLabel jLabel22;
    private javax.swing.JLabel jLabel2b3;
    private javax.swing.JLabel jLabel2b5;
    private javax.swing.JLabel jLabel2b6;
    private javax.swing.JLabel jLabel31;
    private javax.swing.JLabel jLabel32;
    private javax.swing.JLabel jLabel33;
    private javax.swing.JLabel jLabel34;
    private javax.swing.JLabel jLabel35;
    private javax.swing.JLabel jLabel36;
    private javax.swing.JLabel jLabel37;
    private javax.swing.JLabel jLabel38;
    private javax.swing.JLabel jLabel39;
    private javax.swing.JLabel jLabel3b1;
    private javax.swing.JLabel jLabel3b3;
    private javax.swing.JProgressBar jProgressBar;
    private javax.swing.JButton jbOpenProcurementFacility;
    private javax.swing.JLabel jlAccountingAccount;
    private javax.swing.JLabel jlDebe;
    private javax.swing.JLabel jlEntity;
    private javax.swing.JLabel jlHaber;
    private javax.swing.JLabel jlTaxTrans1;
    private javax.swing.JLabel jlItem;
    private javax.swing.JLabel jlProgress;
    private javax.swing.JLabel jlSubTotalTrans2;
    private javax.swing.JLabel jlSubTotalTrans1;
    private javax.swing.JLabel jlTotDebe;
    private javax.swing.JLabel jlTotHaber;
    private javax.swing.JLabel jlTotKilos;
    private javax.swing.JLabel jlUser;
    private javax.swing.JLabel jlWeek;
    private javax.swing.JLabel jlWeek1;
    private javax.swing.JLabel jlprocurement;
    private javax.swing.JLabel jlprocurement1;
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
    private javax.swing.JPanel jpDownloadE10;
    private javax.swing.JPanel jpDownloadE2;
    private javax.swing.JPanel jpDownloadE3;
    private javax.swing.JPanel jpDownloadE4;
    private javax.swing.JPanel jpDownloadE5;
    private javax.swing.JPanel jpDownloadE6;
    private javax.swing.JPanel jpDownloadE7;
    private javax.swing.JPanel jpDownloadE8;
    private javax.swing.JPanel jpDownloadE9;
    private javax.swing.JPanel jpDownloadW;
    private javax.swing.JPanel jpDownloadW1;
    private javax.swing.JPanel jpDownloadW4;
    private javax.swing.JPanel jpDownloadW5;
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
    private javax.swing.JPanel jpProcessingN21;
    private javax.swing.JPanel jpProcessingN22;
    private javax.swing.JPanel jpProcessingN23;
    private javax.swing.JPanel jpProcessingN24;
    private javax.swing.JPanel jpProcessingN25;
    private javax.swing.JPanel jpProcessingN26;
    private javax.swing.JPanel jpProcessingN27;
    private javax.swing.JPanel jpProcessingN28;
    private javax.swing.JPanel jpProcessingN29;
    private javax.swing.JPanel jpProcessingN3;
    private javax.swing.JPanel jpProcessingN30;
    private javax.swing.JPanel jpProcessingN31;
    private javax.swing.JPanel jpProcessingN32;
    private javax.swing.JPanel jpProcessingN33;
    private javax.swing.JPanel jpProcessingN34;
    private javax.swing.JPanel jpProcessingN35;
    private javax.swing.JPanel jpProcessingN36;
    private javax.swing.JPanel jpProcessingN37;
    private javax.swing.JPanel jpProcessingN4;
    private javax.swing.JPanel jpProcessingN5;
    private javax.swing.JPanel jpProcessingN6;
    private javax.swing.JPanel jpProcessingN7;
    private javax.swing.JPanel jpProcessingN8;
    private javax.swing.JPanel jpProcessingN9;
    private javax.swing.JTextField jtfAccountingAccount;
    private javax.swing.JTextField jtfDebe;
    private javax.swing.JTextField jtfEntity;
    private javax.swing.JTextField jtfHaber;
    private javax.swing.JTextField jtfHeadProcurement;
    private javax.swing.JTextField jtfHeadWeek;
    private javax.swing.JTextField jtfTaxTrans1;
    private javax.swing.JTextField jtfItem;
    private javax.swing.JTextField jtfProcurement;
    private javax.swing.JTextField jtfSubTotalTrans2;
    private javax.swing.JTextField jtfSubTotalTrans1;
    private javax.swing.JTextField jtfTotDebe;
    private javax.swing.JTextField jtfTotHaber;
    private javax.swing.JTextField jtfTotKilos;
    private javax.swing.JTextField jtfUserName;
    private javax.swing.JTextField jtfWeek;
    // End of variables declaration//GEN-END:variables

    /*
     * Private methods.
     */
    @SuppressWarnings("unchecked")
    private void initComponentsCustom() {
        SGuiUtils.setWindowBounds(this, 1024, 670);
        
        jbSave.setEnabled(true);
        jbCancel.setText(SGuiConsts.TXT_BTN_CLOSE);
        jbCancel.setPreferredSize(new Dimension(75, 23));

        msCompanyName = SDataReadDescriptions.getCatalogueDescription((SClientInterface) miClient, SDataConstants.CFGU_CO, new int[]{miClient.getSession().getConfigCompany().getCompanyId()}, SLibConstants.DESCRIPTION_NAME);

        moImportationsGrid = new SGridPaneForm(miClient, SModConsts.CFGX_SWAP_PROCUREMENT_WEEKS_MOV, 1, "Movimientos", null) {
            @Override
            public void actionMouseClicked() {
                actionOpenSelectedWeekProcurementFacility();
            }
            
            @Override
            public void initGrid() {
                setRowButtonsEnabled(false);
            }

            @Override
            public ArrayList<SGridColumnForm> createGridColumns() {
                ArrayList<SGridColumnForm> gridColumnsForm = new ArrayList<>();
                gridColumnsForm.add(new SGridColumnForm(SGridConsts.COL_TYPE_DATE, "Fecha movimiento"));
                gridColumnsForm.add(new SGridColumnForm(SGridConsts.COL_TYPE_TEXT, "Concepto", 300));
                gridColumnsForm.add(new SGridColumnForm(SGridConsts.COL_TYPE_TEXT, "Referencia"));
                gridColumnsForm.add(new SGridColumnForm(SGridConsts.COL_TYPE_DEC_2D, "Debe"));
                gridColumnsForm.add(new SGridColumnForm(SGridConsts.COL_TYPE_DEC_2D, "Haber"));
                gridColumnsForm.add(new SGridColumnForm(SGridConsts.COL_TYPE_TEXT, "Moneda"));
                gridColumnsForm.add(new SGridColumnForm(SGridConsts.COL_TYPE_TEXT, "CoCo clave"));
                gridColumnsForm.add(new SGridColumnForm(SGridConsts.COL_TYPE_TEXT, "CoCo nombre"));
                gridColumnsForm.add(new SGridColumnForm(SGridConsts.COL_TYPE_TEXT, "Cuenta contable clave"));
                gridColumnsForm.add(new SGridColumnForm(SGridConsts.COL_TYPE_TEXT, "Cuenta contable nombre"));
                gridColumnsForm.add(new SGridColumnForm(SGridConsts.COL_TYPE_TEXT, "RFC"));
                gridColumnsForm.add(new SGridColumnForm(SGridConsts.COL_TYPE_TEXT, "usuario siie"));
                gridColumnsForm.add(new SGridColumnForm(SGridConsts.COL_TYPE_DEC_2D, "Costo unitario"));
                gridColumnsForm.add(new SGridColumnForm(SGridConsts.COL_TYPE_DEC_2D, "Cantidad"));
                gridColumnsForm.add(new SGridColumnForm(SGridConsts.COL_TYPE_DEC_0D, "Cajas"));
                
                gridColumnsForm.add(new SGridColumnForm(SGridConsts.COL_TYPE_DEC_0D, "Kilos"));
                
                gridColumnsForm.add(new SGridColumnForm(SGridConsts.COL_TYPE_TEXT, "Tipo movimiento"));
                gridColumnsForm.add(new SGridColumnForm(SGridConsts.COL_TYPE_TEXT, "Item clave"));
                gridColumnsForm.add(new SGridColumnForm(SGridConsts.COL_TYPE_TEXT, "Item nombre"));
                gridColumnsForm.add(new SGridColumnForm(SGridConsts.COL_TYPE_TEXT, "Origen"));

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
            maCRPs = new ArrayList<>();

            ObjectMapper mapper = new ObjectMapper();
            JsonNode config = mapper.readTree(SCfgUtils.getParamValue(miClient.getSession().getStatement(), SDataConstantsSys.CFG_PARAM_SWAP_SERVICES_AVO_CONFIG));

            msSyncUrlRetrieveByMonth = "";
            msSyncUrlRetrieveByWeek = "";
            mnSyncLimit = 0;

            // Recuperar la configuración base:
            String syncHost;

            syncHost = SAuthJsonUtils.getValueOfElementAsText(config, SSwapConsts.CFG_OBJ_AVO_SRV, SSwapConsts.CFG_ATT_URL);

            msSyncUrlRetrieveByMonth = syncHost + SAuthJsonUtils.getValueOfElementAsText(config, SSwapConsts.CFG_OBJ_AVO_SRV_SEASON_EXPORT_MOVEMENTS, SSwapConsts.CFG_ATT_URL);
            msSyncUrlRetrieveByWeek = msSyncUrlRetrieveByMonth.substring(0, msSyncUrlRetrieveByMonth.indexOf("?") + 1);

            mnSyncLimit = SLibUtils.parseInt(SAuthJsonUtils.getValueOfElementAsText(config, SSwapConsts.CFG_OBJ_TXN_PUR_DOC, SSwapConsts.CFG_ATT_LIMIT));

            // Instanciar prepared statements:
            moPrepStatToCountImports = SImportUtils.createPrepStatementToCountImports(miClient.getSession().getStatement());
        }
        catch (Exception e) {
            SLibUtils.showException(this, e);
        }
    }

    private void handleShowException(final Exception e) {
        System.err.println(e);
        SLibUtils.showException(this, e);

        actionPerformedClearMov();
    }

    private void enableFieldsForShowingProforms(final boolean setShowingProformsModeOn) {
        jbOpenProcurementFacility.setEnabled(setShowingProformsModeOn);
    }
    
    private void initProgress() {
        jlProgress.setText("Preparando la petición...");

        jProgressBar.setValue(0);
        jProgressBar.setStringPainted(false);
        jProgressBar.setIndeterminate(true);
    }

    private void startProgress(final int docs) {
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
    
    private String escapeJson(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", "\\n")
                    .replace("\r", "\\r")
                    .replace("\t", "\\t");
    }

    /**
     * Metodo para actualizar masivamente los movemientos de una semana que hayan sido modificados
     * @param callback
     */
    private void processUpdateAllWeekProcurementFacility(final SProgressCallback callback) throws Exception {
        int countUpdated = 0;
        int total = smaEdited.size();
        Exception exception = null;

        try {
            // Iniciar el progreso
            startProgress(total);

            // Construir el JSON de manera más eficiente
            StringBuilder jsonBody = new StringBuilder("");
            StringBuilder jsonMovements = new StringBuilder("");
            jsonBody
                .append("{")
                    .append("\"user_name\": ").append("\"").append(miClient.getSession().getUser().getName()).append("\",")
                    .append("\"movements\": ").append("[");
            
            for (int i = 0; i < smaEdited.size(); i++) {
                SImportWeekMovProcurementFacility row = maBaseDocuments.get(smaEdited.get(i)); // smaEdited guarda posiciones en maBaseDocuments

                // Actualizar progreso
                int progress = (int) ((++countUpdated / (double) total) * 100);
                callback.onProgress(progress);

                // Construir el objeto JSON
                jsonMovements
                .append("{")
                    .append("\"id\": ").append(row.Id).append(",")
                    // Movimientos con ítem DM: el ítem se deja vacío en SIIE, pero al portal se le devuelve su ítem original
                    .append("\"item_erp_id\": ").append(row.Item.Id == 0 && row.isSourceItemEmptied() ? row.moSourceItem.Id : row.Item.Id).append(",")
                    .append("\"concept\": \"").append(escapeJson(row.Concept)).append("\",")
                    .append("\"reference\": \"").append(escapeJson(row.Reference)).append("\",")
                    .append("\"unit_cost\": ").append(row.Unit_cost).append(",")
                    .append("\"stock_in\": ").append(row.Stock_in).append(",")
                    .append("\"cash\": ").append( row.Debe != 0 ? row.Debe : row.Haber ).append(",")
                    .append("\"cost_center_code\": \"").append( row.getDataCostCenter() != null ? row.getDataCostCenter().getPkCostCenterIdXXX() : "" ).append("\",")
                    .append("\"accounting_account_code\": \"").append( row.oDataAccount.getPkAccountIdXXX() ).append("\",")
                    .append("\"business_partners\": ").append( row.oDataBizPartner != null ? "[{ "
                            + "\"business_partner_erp_id\": " + row.oDataBizPartner.getPkBizPartnerId() + ", "
                            + "\"business_partner_type\": " + (row.oDataBizPartner.getIsAttributeEmployee() ? 2 : 1)
                            + " }]" : "[]" ).append(",")
                    .append("\"id_cob\": \"").append( row.moDataAccountCash != null ? row.moDataAccountCash.getPkCompanyBranchId() : "").append("\",")
                    .append("\"id_ent\": \"").append( row.moDataAccountCash != null ? row.moDataAccountCash.getPkAccountCashId() : "").append("\",")
                    .append("\"is_purchase_expense\": ").append(row.isPurchaseExpense);
                       
                    if (row.Is_invoiced) {
                        jsonMovements.append(", ").append("\"taxes_info\": ").append("{"
                                + "\"iva16\": " 
                                    + "{"
                                        + "\"taxKey\" : " + (row.getTaxKeyTrans1().length > 0 ? "[" + row.getTaxKeyTrans1()[0] + ", " + row.getTaxKeyTrans1()[1] + "]" : "[]" ) +  ", "
                                        + "\"taxableBase\" : " + row.getTaxableBaseTrans1() + ", "
                                        + "\"impuesto\" : " + row.getTaxTrans1()
                                    + "},"
                                + "\"iva0\": "
                                    + "{"
                                        + "\"taxKey\" : " + (row.getTaxKeyTrans2().length > 0 ? "[" + row.getTaxKeyTrans2()[0] + ", " + row.getTaxKeyTrans2()[1] + "]" : "[]" ) +  ", "
                                        + "\"taxableBase\" : " + row.getTaxableBaseTrans2() + ", "
                                        + "\"impuesto\" : " + row.getTaxTrans2()
                                    + "},"
                                + "\"ivaExcento\": "
                                    + "{"
                                        + "\"taxKey\" : " + (row.getTaxKeyTrans3().length > 0 ? "[" + row.getTaxKeyTrans3()[0] + ", " + row.getTaxKeyTrans3()[1] + "]" : "[]" ) +  ", "
                                        + "\"taxableBase\" : " + row.getTaxableBaseTrans3() + ", "
                                        + "\"impuesto\" : " + row.getTaxTrans3()
                                    + "},"
                                + "\"retention1\": "
                                    + "{"
                                        + "\"taxKey\" : " + (row.getTaxKeyRetention1().length > 0 ? "[" + row.getTaxKeyRetention1()[0] + ", " + row.getTaxKeyRetention1()[1] + "]" : "[]" ) +  ", "
                                        + "\"impuesto\" : " + row.getRetention1()
                                    + "},"
                                + "\"retention2\": "
                                    + "{"
                                        + "\"taxKey\" : " + (row.getTaxKeyRetention2().length > 0 ? "[" + row.getTaxKeyRetention2()[0] + ", " + row.getTaxKeyRetention2()[1] + "]" : "[]" ) +  ", "
                                        + "\"impuesto\" : " + row.getRetention2()
                                    + "}"
                                + "}");
                    }

                    if (row.isPurchaseExpense) {
                        jsonMovements.append(", ").append("\"purchase_expense_base_item_erp_id\": ").append(row.Item.Id);
                        jsonMovements.append(", ").append("\"purchase_expense_aux_item_erp_id\": ").append(row.ItemAuxPurchaseExpense.Id);
                    }

                jsonMovements.append("}");

                if (i < (smaEdited.size() - 1)) {
                    jsonMovements.append(",");
                }
            }
            jsonBody.append(jsonMovements);
            jsonBody.append("]")
                .append("}");

            // Enviar la petición (aquí no hay progreso, pero se puede reportar)
            callback.onProgress(95); // 95% = proceso casi completo

            // Hacer la petición HTTP
            try {
                ObjectMapper mapper = new ObjectMapper();
                JsonNode config = mapper.readTree(SCfgUtils.getParamValue(
                    miClient.getSession().getStatement(), 
                    SDataConstantsSys.CFG_PARAM_SWAP_SERVICES_AVO_CONFIG
                ));
                String baseUrl = SAuthJsonUtils.getValueOfElementAsText(
                    config, 
                    SSwapConsts.CFG_OBJ_AVO_SRV, 
                    SSwapConsts.CFG_ATT_URL
                );
                String url = baseUrl + SAuthJsonUtils.getValueOfElementAsText(
                    config, 
                    SSwapConsts.CFG_OBJ_AVO_SRV_UPDATE_WEEK, 
                    SSwapConsts.CFG_ATT_URL
                );

                String cleanToken = sAmeToken.trim().replaceAll("^\"|\"$", "");
                String responseBody = SExportUtils.requestSwapService(
                    "", 
                    url, 
                    SHttpConsts.METHOD_PATCH, 
                    jsonBody.toString(), 
                    "Bearer " + cleanToken, 
                    "", 
                    SSwapConsts.TIME_30_SEC
                );

                JsonNode responseJson = mapper.readTree(responseBody);

                callback.onProgress(100);
                
                if (responseJson.isArray()) {
                    boolean hasError = false;

                    for (JsonNode node : responseJson) {
                        String status = node.path("status").asText();
                        String message = node.path("message").asText();
                        int id = node.path("id").asInt();

                        if ("error".equals(status)) {
                            hasError = true;
                            System.err.println("Error en ID " + id + ": " + message);
                        } else if ("success".equals(status)) {
                            System.out.println("Éxito en ID " + id + ": " + message);
                        }
                    }

                    if (hasError) {
                        // Manejar que hubo errores
                        throw new Exception("Se encontraron errores en la petición");
                    }
                }

                if (responseJson.has("error")) {
                    throw new Exception("Portal ame respondió: " + responseBody);
                }

            } catch (SHttpStatusCodeException ex) {
                throw new Exception(ex.getMessage());
            } catch (Exception ex) {
                throw new Exception(ex.getMessage());
            }

        } catch (Exception e) {
            exception = e;
            throw e;
        } finally {
            if (exception == null) {
                enableFieldsForShowingProforms(true);
            }
        }
    }
    
    /**
     * Metodo principal para actualizar los movimientos que hayan sido modificados
     */
    public void actionUpdateWeek() {
        // Validar que haya elementos editados: movimientos del portal y renglones generados (impuestos, retenciones y contrapartidas)
        int totalEdited = smaEdited.size() + moPendingGeneratedEdits.size();

        if (totalEdited == 0) {
            miClient.showMsgBoxInformation("No hay registros editados para actualizar.");
            return;
        }

        // Confirmar antes de actualizar
        int confirm = miClient.showMsgBoxConfirm("¿Estás seguro de actualizar " + totalEdited + " registro(s)?");
        if (confirm != 0) {
            return;
        }

        if (smaEdited.isEmpty()) {
            // Solo hay renglones generados: no se envían al portal, solo se guardan en memoria en la pantalla de bodegas
            commitPendingGeneratedEdits();
            miClient.showMsgBoxInformation("¡Actualización completada exitosamente!");
            return;
        }

        try {
            mbDocumentsBeingUpdated = true; // Evita eventos durante la actualización

            initProgress(); // Inicializa la barra de progreso
            SwingWorker<Void, Integer> worker = new SwingWorker<Void, Integer>() {
                @Override
                protected Void doInBackground() throws Exception {
                    // Llamar al método con callback de progreso
                    processUpdateAllWeekProcurementFacility(progress -> {
                        publish(progress);
                    });
                    return null;
                }

                @Override
                protected void process(List<Integer> chunks) {
                    int latest = chunks.get(chunks.size() - 1);
                    jProgressBar.setValue(latest); // Actualiza en EDT
                }

                @Override
                protected void done() {
                    clearProgress(); // Limpia la barra de progreso
                    mbDocumentsBeingUpdated = false;

                    try {
                        // Verificar si hubo errores
                        get(); // Esto lanza excepción si ocurrió en doInBackground

                        // Los movimientos del portal ya se enviaron: ahora se guardan los renglones generados editados
                        smaEdited.clear();
                        commitPendingGeneratedEdits();
                        miClient.showMsgBoxInformation("¡Actualización completada exitosamente!");
                    } catch (Exception e) {
                        miClient.showMsgBoxWarning("Error en la actualización: " + e.getMessage());
                    }
                }
            };

            worker.execute();

        } catch (Exception e) {
            clearProgress();
            mbDocumentsBeingUpdated = false;
            handleShowException(e);
        }
    }

    /**
     * Pasa a la pantalla de bodegas las ediciones pendientes de renglones generados (impuestos, retenciones y contrapartidas),
     * para que se usen al contabilizar. No se envían al portal.
     */
    private void commitPendingGeneratedEdits() {
        moParent.saveGeneratedEdits(oProcurementFacility.FacilitySeasonWeekId, oProcurementFacility.accountingTypeId, moPendingGeneratedEdits.values());
        moPendingGeneratedEdits.clear();
    }

    /**
     * Metodo para obtener los movimientos de la semana del protal AME
     */
    private void processShowWeekProcurementFacility(final HttpURLConnection connection, final SProgressCallback callback) throws Exception {
        int countRetreived = 0;
        Exception exception = null;
        Statement statement = miClient.getSession().getStatement();
        try {
            try (InputStream is = connection.getInputStream()) {
                ObjectMapper mapper = new ObjectMapper();
                JsonNode root = mapper.readTree(is);

                if (root.isArray()) {
                    startProgress(root.size());

                    for (JsonNode docNode : root) {
                        callback.onProgress((int) ((++countRetreived / (double) root.size()) * 100));
                        SImportWeekMovProcurementFacility oWeekProcurementFacility = new SImportWeekMovProcurementFacility(docNode, statement, (SClientInterface) miClient, oProcurementFacility);
                        oWeekProcurementFacility.setMnFacilitySeasonWeekId(oProcurementFacility.FacilitySeasonWeekId);
                        oWeekProcurementFacility.setMnSortingPosition(oProcurementFacility.mnSortingPosition);
                        maBaseDocuments.add(oWeekProcurementFacility);
                    }
                }

                // Renglones generados (impuestos y contrapartidas), igual que al contabilizar
                moPendingGeneratedEdits.clear();
                moBatchHeader = moParent.requestBatchHeader(oProcurementFacility);
                rebuildGeneratedMovements();

                callback.onProgress(100);
                enableFieldsForShowingProforms(true);
                
                SClientInterface client = (SClientInterface) miClient;
                
                jtfHeadProcurement.setText(oProcurementFacility.ProcurementFacilityName);
                jtfHeadWeek.setText(client.getSessionXXX().getFormatters().getDbmsDateFormat().format(oProcurementFacility.StartDate) + " a " + client.getSessionXXX().getFormatters().getDbmsDateFormat().format(oProcurementFacility.EndDate));
                
                updateTotals();
                itemStateChangedDocType(true);
            }
        }
        catch (Exception e) {
            exception = e;
            handleShowException(e);
        }
        finally {
            mbDocumentsBeingUpdated = false; // enables item state change events from being handled again!

            if (exception != null) {
                throw exception;
            }
        }
    }
    
    /**
     * Vuelve a generar los renglones de impuestos y contrapartidas a partir de los movimientos del portal.
     * Las ediciones manuales guardadas en la pantalla de bodegas prevalecen sobre los renglones recalculados.
     * Orden: movimiento 1, sus impuestos (IVA y retenciones), movimiento 2, sus impuestos, ..., contrapartidas.
     */
    private void rebuildGeneratedMovements() {
        maImportedDocuments.clear();

        if (moBatchHeader != null) {
            maImportedDocuments.addAll(moParent.buildPreviewMovements(moBatchHeader, maBaseDocuments, moPendingGeneratedEdits));
        }
        else {
            maImportedDocuments.addAll(maBaseDocuments);
        }
    }

    /**
     * Calcula los totales con los mismos importes que se llevan a la póliza:
     * cargo = total sin IVA (si aplica) o Debe; abono = Haber. Los kilos solo cuentan los movimientos del portal.
     */
    private void updateTotals() {
        totDebe = 0;
        totHaber = 0;
        totKilos = 0;

        for (int i = 0; i < maImportedDocuments.size(); i++) {
            SImportWeekMovProcurementFacility oMov = maImportedDocuments.get(i);
            totDebe += oMov.getAccountingDebit();
            totHaber += oMov.getHaber();

            if (!oMov.isGenerated()) {
                totKilos += oMov.getStock_in(); // los impuestos copian los kilos de su movimiento base
            }
        }

        jtfTotDebe.setText(String.valueOf(SLibUtils.roundAmount(totDebe)));
        jtfTotHaber.setText(String.valueOf(SLibUtils.roundAmount(totHaber)));
        jtfTotKilos.setText(String.valueOf(totKilos));
    }

    public boolean validateFields(){
        boolean valid = true;
        return valid;
    }

    /**
     * Metodo principal para obtener los movimientos de la semana
     */
    public void actionShowWeek() {
        boolean validation;
        validation = validateFields();

        if (validation) {
            try {
                mbDocumentsBeingUpdated = true;

                String charset = java.nio.charset.StandardCharsets.UTF_8.name();
                
                String urlQuery;
                urlQuery = msSyncUrlRetrieveByMonth;
                
                urlQuery = urlQuery.replace("<facility_season_week_id>", "" + oProcurementFacility.FacilitySeasonWeekId);
                urlQuery = urlQuery.replace("<company_id>", "" + miClient.getSession().getConfigCompany().getCompanyId());
                urlQuery = urlQuery.replace("<accounting_type_id>", "" + oProcurementFacility.accountingTypeId);

                URL url = new URL(urlQuery);

                HttpURLConnection connection = (HttpURLConnection) url.openConnection();

                connection.setConnectTimeout(SSwapConsts.TIME_30_SEC); // timeout para conectar
                connection.setReadTimeout(SSwapConsts.TIME_30_SEC); // timeout para leer la respuesta
                connection.setRequestMethod(SHttpConsts.METHOD_GET);

                if (sAmeToken != null && !sAmeToken.isEmpty()) {
                    // Eliminar comillas dobles al inicio y al final
                    String cleanToken = sAmeToken.trim().replaceAll("^\"|\"$", "");

                    // Debug (opcional)
                    connection.setRequestProperty("Authorization", "Bearer " + cleanToken);
                }
                
                connection.setRequestProperty("Accept-Charset", charset);
                connection.setRequestProperty("Content-Type", "application/json");
                connection.setRequestProperty("Accept", "application/json");                
                
                connection.setDoInput(true); // true is already the default value!
                initProgress();

                SwingWorker<Void, Integer> worker = new SwingWorker<Void, Integer>() {

                    @Override
                    protected Void doInBackground() throws Exception {
                        processShowWeekProcurementFacility(connection, progress -> {
                            publish(progress);
                        });
                        return null;
                    }

                    @Override
                    protected void process(List<Integer> chunks) {
                        int latest = chunks.get(chunks.size() - 1);
                        jProgressBar.setValue(latest);   // runs on EDT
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
     * Metodo para limpiar la tabla de movimientos
     */
    private void actionPerformedClearMov() {
        try {
            mbDocumentsBeingUpdated = true; // prevents item-state-change events from being handled!
            maImportedDocuments.clear();
            maBaseDocuments.clear();
            maCRPs.clear();

            moImportationsGrid.populateGrid(new Vector<>());
            moImportationsGrid.getTable().setRowSorter(null);
            moImportationsGrid.getTable().getTableHeader().setReorderingAllowed(false);

            enableFieldsForShowingProforms(false);

            jlStatus.setText("");
            clearProgress();
        }
        catch (Exception e) {
            System.err.println(e);
            SLibUtils.showException(this, e);
        }
        finally {
            mbDocumentsBeingUpdated = false; // enables item state change events from being handled again!
        }
    }

    /**
     * Metodo para abrir un movimiento para poder editarlo.
     * Los movimientos del portal se marcan para enviarse al portal al guardar; los renglones generados
     * (impuestos y contrapartidas) se guardan en memoria en la pantalla de bodegas y se usan al contabilizar.
     */
    private void actionOpenSelectedWeekProcurementFacility() {
        // El renglón se identifica por su posición: los impuestos generados comparten el Id de su movimiento base
        int index = moImportationsGrid.getTable().getSelectedRow();

        if (index < 0 || index >= maImportedDocuments.size()) {
            return;
        }

        SImportWeekMovProcurementFacility selected = maImportedDocuments.get(index);

        moForm = new SFormEditWeekProcurementFacility(miClient, mnFormType, "", maImportedAccountingaccount, maImportedCostCenter, maImportedItems);
        moForm.reloadCatalogues();
        moForm.setValue(FORM_TYPE_WEEK_PROCUREMENT_FACILITY, selected);
        moForm.setVisible(true);

        if (moForm.getFormResult() == SGuiConsts.FORM_RESULT_OK) {
            SImportWeekMovProcurementFacility weekProcurementFacility = (SImportWeekMovProcurementFacility) moForm.getValue(1);

            copyEditedValues(weekProcurementFacility, selected);

            if (selected.isGenerated()) {
                // Renglón generado: queda pendiente hasta que se presione Guardar; la edición manual prevalece sobre el renglón recalculado
                if (!selected.msGeneratedKey.isEmpty()) {
                    moPendingGeneratedEdits.put(selected.msGeneratedKey, selected.duplicate());
                }
            }
            else {
                // Movimiento del portal: se envía al portal al guardar
                selected.recalcTotalSinIva();

                // Se guarda su posición entre los movimientos del portal (en la tabla cambia al recalcular los impuestos)
                int baseIndex = indexOfInstance(maBaseDocuments, selected);

                if (baseIndex >= 0 && !smaEdited.contains(baseIndex)) {
                    smaEdited.add(baseIndex);
                }
            }

            // Los impuestos y contrapartidas dependen de los movimientos: recalcularlos (conservando ediciones manuales)
            rebuildGeneratedMovements();
            updateTotals();
            populateWeekProcurementFacilityGrid(maImportedDocuments, true);

            // Volver a seleccionar el movimiento editado; si era un renglón generado (se recrea), conservar la posición
            int newIndex = indexOfInstance(maImportedDocuments, selected);
            if (newIndex < 0) {
                newIndex = Math.min(index, maImportedDocuments.size() - 1);
            }
            if (newIndex >= 0) {
                moImportationsGrid.setSelectedGridRow(newIndex);
            }
        }
    }

    /**
     * Posición de un renglón en la lista, comparando por instancia (no por equals).
     */
    private static int indexOfInstance(final List<SImportWeekMovProcurementFacility> list, final SImportWeekMovProcurementFacility row) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i) == row) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Copia al renglón los valores capturados en la forma de edición.
     * @param source Valores capturados.
     * @param target Renglón a actualizar.
     */
    private void copyEditedValues(final SImportWeekMovProcurementFacility source, final SImportWeekMovProcurementFacility target) {
        target.setConcept(source.Concept);
        target.setReference(source.Reference);
        target.setDebe(source.Debe);
        target.setHaber(source.Haber);
        target.setFiscal_id(source.Fiscal_id);
        target.setUnit_cost(source.Unit_cost);
        target.setStock_in(source.Stock_in);

        target.setCurrency(
            source.oCurrency.Id,
            source.oCurrency.Code,
            source.oCurrency.Name
        );

        target.setItem(
            source.Item.Id,
            source.Item.Code,
            source.Item.Name
        );

        target.setIsPurchaseExpense(source.isPurchaseExpense);

target.setItemAuxPurchaseExpense(
            source.ItemAuxPurchaseExpense.Id,
            source.ItemAuxPurchaseExpense.Code,
            source.ItemAuxPurchaseExpense.Name
        );

        target.setDataAccount(source.oDataAccount);
        target.setDataAccountMajor(source.oDataAccountMajor);
        target.setDataCostCenter(source.oDataCostCenter);
        target.setDataBizPartner(source.oDataBizPartner);
        target.setDataAccountCash(source.moDataAccountCash);

        target.setTaxKeyTrans1(source.TaxKeyTrans1);
        target.setTaxKeyTrans2(source.TaxKeyTrans2);
        target.setTaxKeyTrans3(source.TaxKeyTrans3);

        target.setTaxTrans1(source.taxTrans1);
        target.setTaxTrans2(source.taxTrans2);
        target.setTaxTrans3(source.taxTrans3);

        target.setTaxableBaseTrans1(source.taxableBaseTrans1);
        target.setTaxableBaseTrans2(source.taxableBaseTrans2);
        target.setTaxableBaseTrans3(source.taxableBaseTrans3);

        target.setTaxKeyRetention1(source.TaxKeyRetention1);
        target.setTaxKeyRetention2(source.TaxKeyRetention2);

        target.setRetention1(source.retention1);
        target.setRetention2(source.retention2);
    }

    private void populateWeekProcurementFacilityGrid(final ArrayList<SImportWeekMovProcurementFacility> movements,
            final boolean focusMovementsGridTable) {
        moImportationsGrid.populateGrid(new Vector<>(movements), this);
        moImportationsGrid.getTable().setRowSorter(null);
        moImportationsGrid.getTable().getTableHeader().setReorderingAllowed(false);
        moImportationsGrid.getTable().setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        moImportationsGrid.setSelectedGridRow(0);

        if (focusMovementsGridTable) {
            moImportationsGrid.getTable().requestFocusInWindow();
        }
        
        jlStatus.setText("Movimientos elegibles: "
                + SLibUtils.DecimalFormatInteger.format(maImportedDocuments.size()));
    }

    private void itemStateChangedDocType(final boolean focusDocumentsGridTable) {
        populateWeekProcurementFacilityGrid(maImportedDocuments, focusDocumentsGridTable);
    }
    
    private void renderCurrentMovement() {
        SGridRow row = moImportationsGrid.getSelectedGridRow();
        
        if(row != null) {
            SImportWeekMovProcurementFacility oMov = (SImportWeekMovProcurementFacility) row;
            
            jtfAccountingAccount.setText(oMov.getDataAccount().getAccount());
            jtfDebe.setText(String.valueOf(oMov.getDebe()));
            jtfHaber.setText(String.valueOf(oMov.getHaber()));
            jtfItem.setText(String.valueOf(oMov.getItem().Name));
            if (oMov.getDataAccountCash() != null) {
                jtfEntity.setText(String.valueOf(oMov.getDataAccountCash().getPkAccountCashId()));
            }
            jtfSubTotalTrans1.setText(String.valueOf(oMov.getSubtotalTrans1()));
            jtfTaxTrans1.setText(String.valueOf(oMov.getTaxTrans1()));
            jtfSubTotalTrans2.setText(String.valueOf(oMov.getSubtotalTrans2()));
        } else {
            jtfAccountingAccount.setText("");
            jtfDebe.setText("");
            jtfHaber.setText("");
            jtfItem.setText("");
            jtfEntity.setText("");
            jtfSubTotalTrans1.setText("");
            jtfTaxTrans1.setText("");
            jtfSubTotalTrans2.setText("");
        }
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
                        + "No se podrá importar movimientos, hasta que se seleccione una sucursal de la empresa.");
            }

            super.windowActivated();
        }
    }

    @Override
    public void resetForm() {
        removeAllListeners();

        mnFormResult = 0;
        mbFirstActivation = true;
        smaEdited.clear();
        moPendingGeneratedEdits.clear();

        mbExportPaymentRequests = false;

        actionPerformedClearMov();

        addAllListeners();
    }

    @Override
    public void addAllListeners() {
        jbOpenProcurementFacility.addActionListener(this);
    }

    @Override
    public void removeAllListeners() {
        jbOpenProcurementFacility.removeActionListener(this);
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
        super.windowClosed();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() instanceof JButton) {
            JButton button = (JButton) e.getSource();

            if (button == jbOpenProcurementFacility) {
                actionOpenSelectedWeekProcurementFacility();
            }
            else if (button == jbSave) {
                actionSave();
            }
        }
    }

    @Override
    public void valueChanged(ListSelectionEvent e) {
        if (!e.getValueIsAdjusting()) {
            renderCurrentMovement();
        }
    }
    
    @Override
    public void actionSave() {
        if (jbSave.isEnabled()) {
            actionUpdateWeek();
        }
    }
}
