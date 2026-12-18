/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */

package erp.mtrn.view;

import cfd.DCfdConsts;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import erp.SClientUtils;
import erp.SFileUtilities;
import erp.client.SClientInterface;
import erp.data.SDataConstants;
import erp.data.SDataConstantsSys;
import erp.data.SDataReadDescriptions;
import erp.data.SDataUtilities;
import erp.gui.SModuleUtilities;
import erp.lib.SLibConstants;
import erp.lib.SLibUtilities;
import erp.lib.data.SDataRegistry;
import erp.lib.data.SDataSqlUtilities;
import erp.lib.form.SFormUtilities;
import erp.lib.table.STabFilterDatePeriod;
import erp.lib.table.STabFilterDeleted;
import erp.lib.table.STableColumn;
import erp.lib.table.STableConstants;
import erp.lib.table.STableField;
import erp.lib.table.STableSetting;
import erp.mbps.data.SDataBizPartner;
import erp.mbps.data.SDataBizPartnerBranch;
import erp.mbps.data.SDataBizPartnerBranchAddress;
import erp.mbps.data.SDataBizPartnerBranchContact;
import erp.mcfg.data.SCfgUtils;
import erp.mcfg.data.SDataCurrency;
import erp.mfin.form.SDialogAccountingMoveDpsBizPartner;
import erp.mitm.data.SDataUnit;
import erp.mmkt.data.SDataCustomerConfig;
import erp.mod.SModConsts;
import erp.mod.SModSysConsts;
import erp.mod.cfg.db.SDbFunctionalSubArea;
import erp.mod.cfg.utils.SAuthDBUtils;
import erp.mod.cfg.utils.SAuthJsonUtils;
import erp.mod.cfg.utils.SAuthorizationUtils;
import erp.mod.hrs.utils.SDocUtils;
import erp.mod.trn.db.SDbSupplierFile;
import erp.mod.trn.db.SDbSupplierFileProcess;
import erp.mod.trn.db.SDbSwapDataProcessing;
import erp.mod.trn.form.SDialogDocumentAuthornComments;
import erp.mqlt.data.SDpsQualityUtils;
import erp.mtrn.data.SCfdUtils;
import erp.mtrn.data.SCfdUtilsHandler;
import erp.mtrn.data.SDataCfd;
import erp.mtrn.data.SDataDps;
import erp.mtrn.data.SDataDpsEntry;
import erp.mtrn.data.SDataDpsEntryIogEntryTransfer;
import erp.mtrn.data.SDataMinorChangesDps;
import erp.mtrn.data.SDataPdf;
import erp.mtrn.data.SDataUserDnsDps;
import erp.mtrn.data.SThinDps;
import erp.mtrn.data.STrnUtilities;
import erp.mtrn.data.cfd.SDialogCfdRenderer;
import erp.mtrn.form.SDialogAnnulCfdi;
import erp.mtrn.form.SDialogContractAnalysis;
import erp.mtrn.form.SDialogDpsFinder;
import erp.mtrn.form.SDialogDpsMaterialRequestLink;
import erp.mtrn.form.SDialogPrintCfdiMasive;
import erp.mtrn.form.SDialogUpdateDpsData;
import erp.mtrn.form.SDialogUpdateDpsDate;
import erp.mtrn.form.SDialogUpdateDpsDeliveryAddress;
import erp.mtrn.form.SDialogUpdateDpsLogistics;
import erp.mtrn.form.SDialogUpdateDpsReferenceComms;
import erp.mtrn.form.SDialogUpdateDpsSalesAgentComms;
import erp.musr.data.SDataUser;
import erp.print.SDataConstantsPrint;
import erp.swap.SHttpConsts;
import erp.swap.SSwapConsts;
import erp.swap.SSwapUtils;
import erp.swap.SSyncType;
import erp.swap.form.SDialogPdfViewer;
import erp.swap.form.SDocument;
import erp.swap.utils.SAuthzUtils;
import erp.swap.utils.SDataRejectResource;
import erp.swap.utils.SExportDataAuthActor;
import erp.swap.utils.SExportUtils;
import erp.swap.utils.SImportUtils;
import erp.swap.utils.SResponses;
import erp.swap.utils.SServicesUtils;
import erp.table.SFilterConstants;
import erp.table.STabFilterDnsDps;
import erp.table.STabFilterDocumentNature;
import erp.table.STabFilterFunctionalArea;
import erp.table.STabFilterUsers;
import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.event.KeyEvent;
import java.io.File;
import java.io.FileNotFoundException;
import java.sql.ResultSet;
import java.sql.Statement;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Map;
import java.util.Vector;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JProgressBar;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.view.JasperViewer;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import sa.gui.util.SUtilConsts;
import sa.lib.SLibConsts;
import sa.lib.SLibUtils;
import sa.lib.grid.SGridConsts;
import sa.lib.grid.SGridUtils;
import sa.lib.gui.SGuiClient;
import sa.lib.gui.SGuiConsts;
import sa.lib.gui.SGuiParams;
import sa.lib.gui.SGuiUtils;

/**
 * BUSINESS PARTNER BLOCKING NOTES:
 * Business Partner Blocking applies only to order and document for purchases and sales,
 * aswell as printing them.
 * Estimates, contracts and credit notes are independent.
 * 
 * PARA LA HABILITACIÓN DE ENVÍO DE ARCHIVOS CREAR UNA VARIABLE DE ENTORNO DE SISTEMA CON LAS CREDENCIALES DE GOOGLE
 * Nombre de la variable: GOOGLE_APPLICATION_CREDENTIALS
 * Valor de la variable: ruta accesible al archivo JSON.
 * 
 * @author Sergio Flores, Alfredo Pérez, Isabel Servín, Edwin Carmona, Claudio Peña, Sergio Flores, Rodrigo Ayala
 */
public class SViewDps extends erp.lib.table.STableTab implements java.awt.event.ActionListener {
    
    private javax.swing.JButton jbAnnul;
    private javax.swing.JButton jbImport;
    private javax.swing.JButton jbCopy;
    private javax.swing.JButton jbChangeDeliveryAddress;
    private javax.swing.JButton jbChangeAgentSupervisor;
    private javax.swing.JButton jbSetDeliveryDate;
    private javax.swing.JButton jbChangeDpsDate;
    private javax.swing.JButton jbSetReferenceCommissions;
    private javax.swing.JButton jbViewNotes;
    private javax.swing.JButton jbViewLinks;
    private javax.swing.JButton jbRevertLinks;
    private javax.swing.JButton jbViewContractAnalysis;
    private javax.swing.JButton jbViewAccountingRecord;
    private javax.swing.JButton jbViewAccountingDetailsDps;
    private javax.swing.JButton jbViewAccountingDetailsBizPartner;
    private javax.swing.JButton jbPrint;
    private javax.swing.JButton jbPrintByRange;
    private javax.swing.JButton jbPrintAcknowledgmentCancellation;
    private javax.swing.JButton jbPrintPhotoInvoice;
    private javax.swing.JButton jbPrintEnglish;
    private javax.swing.JButton jbPrintContractKgAsTon;
    private javax.swing.JButton jbPrintContractMoves;
    private javax.swing.JButton jbPrintOrderGoods;
    private javax.swing.JButton jbShowCfdiXml;
    private javax.swing.JButton jbGetCfdiXml;
    private javax.swing.JButton jbShowDocPdf;
    private javax.swing.JButton jbGetDocPdf;
    private javax.swing.JButton jbGetAcknowledgmentCancellation;
    private javax.swing.JButton jbSignXml;
    private javax.swing.JButton jbValidateCfdi;
    private javax.swing.JButton jbGetCfdiStatus;
    private javax.swing.JButton jbSendByEmail;
    private javax.swing.JButton jbExportDataToSwapServices;
    private javax.swing.JButton jbResetPacFlags;
    private javax.swing.JButton jbImportCfdiWithOutDps;
    private javax.swing.JButton jbImportCfdiWithDps;
    private javax.swing.JButton jbImportMatRequest;
    private javax.swing.JButton jbChangeDpsEntryItem;
    private javax.swing.JButton jbRestoreCfdStamped;
    private javax.swing.JButton jbRestoreCfdCancelAck;
    private javax.swing.JButton jbAuthWebUpldSupportFiles;
    private javax.swing.JButton jbAuthWebStartAuth;
    private javax.swing.JButton jbAuthWebViewAuthLog;
    private javax.swing.JButton jbAuthWebDnldSupportFiles;
    private javax.swing.JButton jbAuthWebClearSupportFiles;
    private javax.swing.JButton jbAuthWebAnnullAuth;
    private javax.swing.JButton jbAuthWebForceCheckStatus;
    private javax.swing.JButton jbAuthWebViewAuthComments;
    private javax.swing.JButton jbAuthWebDnldAllFiles;
    private javax.swing.JButton jbAuthWebUpdateData;
    private erp.table.STabFilterUsers moTabFilterUser;
    private erp.lib.table.STabFilterDeleted moTabFilterDeleted;
    private erp.lib.table.STabFilterDatePeriod moTabFilterDatePeriod;
    private erp.table.STabFilterDocumentNature moTabFilterDocumentNature;
    private erp.table.STabFilterFunctionalArea moTabFilterFunctionalArea;
    private erp.table.STabFilterDnsDps moTabFilterDnsDps;
    private erp.mtrn.form.SDialogDpsFinder moDialogDpsFinder;
    private javax.swing.JFileChooser moAuthWebFileChooser;
    private erp.mtrn.form.SDialogUpdateDpsDeliveryAddress moDialogUpdateDpsDeliveryAddress;
    private erp.mtrn.form.SDialogUpdateDpsSalesAgentComms moDialogUpdateDpsSalesAgentComms;
    private erp.mtrn.form.SDialogUpdateDpsLogistics moDialogUpdateDpsLogistics;
    private erp.mtrn.form.SDialogUpdateDpsData moDialogUpdateDpsData;
    private erp.mtrn.form.SDialogUpdateDpsDate moDialogUpdateDpsDate;
    private erp.mtrn.form.SDialogUpdateDpsReferenceComms moDialogUpdateDpsRefCommissions;
    private erp.mtrn.form.SDialogContractAnalysis moDialogContractAnalysis;
    private erp.mfin.form.SDialogAccountingMoveDpsBizPartner moDialogAccountingMoveDpsBizPartner;
    private erp.mtrn.form.SDialogAnnulCfdi moDialogAnnulCfdi;
    private erp.mod.trn.form.SDialogDocumentAuthornComments moDialogAuthComments;
    private erp.mtrn.data.cfd.SDialogCfdRenderer moDialogCfdRenderer;
    private erp.swap.form.SDialogPdfViewer moDialogPdfViewer;
    private java.text.DecimalFormat moUsQuantityFormat;

    private boolean mbIsCatPurchase;
    private boolean mbIsCatSales;
    private boolean mbIsEstEstimates;
    private boolean mbIsEstContracts;
    private boolean mbIsDocOrders;
    private boolean mbIsDocInvoices;
    private boolean mbIsDocCreditNotes;
    
    private boolean mbHasRightNew;
    private boolean mbHasRightEdit;
    private boolean mbHasRightAuthor;
    private boolean mbHasRightDelete;
    private boolean mbHasRightAnnul;
    private boolean mbHasRightLogistics;
    private boolean mbHasRightFinUpdateData;
    
    private boolean mbIsAuthWebPurchasing;
    private boolean mbSwapServicesLinkUp;
    private boolean mbSwapDataProcessing;
    
    private JDialog progressDialog;
    private JProgressBar progressBar;
    
    private int mnModule;
    
    /**
     * View to audit documents.
     * @param client GUI client interface.
     * @param tabTitle View tab title.
     * @param auxType01 Constants defined in SDataConstantsSys (TRNS_CT_DPS...).
     * @param auxType02 Constants defined in SDataConstantsSys (TRNX_TP_DPS...).
     */
    public SViewDps(erp.client.SClientInterface client, java.lang.String tabTitle, int auxType01, int auxType02) {
        super(client, tabTitle, SDataConstants.TRN_DPS, auxType01, auxType02);
        initComponents();
    }

    private void initComponents() {
        // Init view settings and user rights:
        
        mbIsCatPurchase = mnTabTypeAux01 == SDataConstantsSys.TRNS_CT_DPS_PUR;
        mbIsCatSales = mnTabTypeAux01 == SDataConstantsSys.TRNS_CT_DPS_SAL;
        mbIsEstEstimates = mnTabTypeAux02 == SDataConstantsSys.TRNX_TP_DPS_EST_EST;
        mbIsEstContracts = mnTabTypeAux02 == SDataConstantsSys.TRNX_TP_DPS_EST_CON;
        mbIsDocOrders = mnTabTypeAux02 == SDataConstantsSys.TRNX_TP_DPS_ORD;
        mbIsDocInvoices = mnTabTypeAux02 == SDataConstantsSys.TRNX_TP_DPS_DOC;
        mbIsDocCreditNotes = mnTabTypeAux02 == SDataConstantsSys.TRNX_TP_DPS_ADJ;
        
        int rightLevel = 0;
        boolean canAnnul = false;
        
        if (mbIsCatPurchase) {
            mnModule = SDataConstants.MOD_PUR;
            
            if (mbIsEstEstimates || mbIsEstContracts) {
                rightLevel = miClient.getSessionXXX().getUser().hasRight(miClient, SDataConstantsSys.PRV_PUR_DOC_EST).Level;
            }
            else if (mbIsDocOrders) {
                rightLevel = miClient.getSessionXXX().getUser().hasRight(miClient, SDataConstantsSys.PRV_PUR_DOC_ORD).Level;
            }
            else if (mbIsDocInvoices) {
                rightLevel = miClient.getSessionXXX().getUser().hasRight(miClient, SDataConstantsSys.PRV_PUR_DOC_TRN).Level;
            }
            else if (mbIsDocCreditNotes) {
                rightLevel = miClient.getSessionXXX().getUser().hasRight(miClient, SDataConstantsSys.PRV_PUR_DOC_TRN_ADJ).Level;
            }

            canAnnul = miClient.getSessionXXX().getUser().hasRight(miClient, SDataConstantsSys.PRV_PUR_ANNUL).HasRight ||
                    miClient.getSessionXXX().getUser().hasRight(miClient, SDataConstantsSys.PRV_PUR_ANNUL_DAY).HasRight;
        }
        else {
            mnModule = SDataConstants.MOD_SAL;
            
            if (mbIsEstEstimates || mbIsEstContracts) {
                rightLevel = miClient.getSessionXXX().getUser().hasRight(miClient, SDataConstantsSys.PRV_SAL_DOC_EST).Level;
            }
            else if (mbIsDocOrders) {
                rightLevel = miClient.getSessionXXX().getUser().hasRight(miClient, SDataConstantsSys.PRV_SAL_DOC_ORD).Level;
            }
            else if (mbIsDocInvoices) {
                rightLevel = miClient.getSessionXXX().getUser().hasRight(miClient, SDataConstantsSys.PRV_SAL_DOC_TRN).Level;
            }
            else if (mbIsDocCreditNotes) {
                rightLevel = miClient.getSessionXXX().getUser().hasRight(miClient, SDataConstantsSys.PRV_SAL_DOC_TRN_ADJ).Level;
            }

            canAnnul = miClient.getSessionXXX().getUser().hasRight(miClient, SDataConstantsSys.PRV_SAL_ANNUL).HasRight ||
                    miClient.getSessionXXX().getUser().hasRight(miClient, SDataConstantsSys.PRV_SAL_ANNUL_DAY).HasRight;
        }

        mbHasRightNew = rightLevel >= SUtilConsts.LEV_AUTHOR;
        mbHasRightEdit = rightLevel >= SUtilConsts.LEV_AUTHOR;
        mbHasRightAuthor = rightLevel == SUtilConsts.LEV_AUTHOR;
        mbHasRightDelete = rightLevel == SUtilConsts.LEV_MANAGER;
        mbHasRightAnnul = canAnnul;
        mbHasRightLogistics = miClient.getSessionXXX().getUser().hasRight(miClient, SDataConstantsSys.PRV_SAL_CRED).HasRight;
        mbHasRightFinUpdateData = 
            miClient.getSessionXXX().getUser().hasRight(miClient, SDataConstantsSys.ROL_FIN_ADMOR).Level >= SUtilConsts.LEV_EDITOR ||
            miClient.getSessionXXX().getUser().hasRight(miClient, SDataConstantsSys.ROL_FIN_ACCT).Level >= SUtilConsts.LEV_EDITOR ||
            miClient.getSessionXXX().getUser().hasRight(miClient, SDataConstantsSys.ROL_FIN_ACCT_AUX).Level >= SUtilConsts.LEV_EDITOR;
        
        // Init command buttons:

        jbAnnul = new JButton(miClient.getImageIcon(SLibConstants.ICON_ANNUL));
        jbAnnul.setPreferredSize(new Dimension(23, 23));
        jbAnnul.addActionListener(this);
        jbAnnul.setToolTipText("Anular documento");

        jbCopy = new JButton(miClient.getImageIcon(SLibConstants.ICON_COPY));
        jbCopy.setPreferredSize(new Dimension(23, 23));
        jbCopy.addActionListener(this);
        jbCopy.setToolTipText("Copiar documento");
        
        jbImport = new JButton(miClient.getImageIcon(SLibConstants.ICON_DOC_IMPORT));
        jbImport.setPreferredSize(new Dimension(23, 23));
        jbImport.addActionListener(this);
        jbImport.setToolTipText("Importar documento");
        
        jbImportCfdiWithOutDps = new JButton(miClient.getImageIcon(SLibConstants.ICON_DOC_IMPORT_CFD));
        jbImportCfdiWithOutDps.setPreferredSize(new Dimension(23, 23));
        jbImportCfdiWithOutDps.addActionListener(this);
        jbImportCfdiWithOutDps.setToolTipText(mbIsDocInvoices ? "Importar CFDI sin orden de compra" : "Importar CFDI");
        
        jbImportCfdiWithDps = new JButton(miClient.getImageIcon(SLibConstants.ICON_DOC_IMPORT_CFD_DPS));
        jbImportCfdiWithDps.setPreferredSize(new Dimension(23, 23));
        jbImportCfdiWithDps.addActionListener(this);
        jbImportCfdiWithDps.setToolTipText(mbIsDocInvoices ? "Importar CFDI con orden de compra" : "Importar CFDI");
        
        jbImportMatRequest = new JButton(miClient.getImageIcon(SLibConstants.ICON_DOC_IMPORT_MAT_REQ));
        jbImportMatRequest.setPreferredSize(new Dimension(23, 23));
        jbImportMatRequest.addActionListener(this);
        jbImportMatRequest.setToolTipText("Importar requisición");
        
        jbChangeDpsEntryItem = new JButton(miClient.getImageIcon(SLibConstants.ICON_EDIT));
        jbChangeDpsEntryItem.setPreferredSize(new Dimension(23, 23));
        jbChangeDpsEntryItem.addActionListener(this);
        jbChangeDpsEntryItem.setToolTipText("Cambiar cantidad, ítem de referencia, CC o nota de partidas del documento");

        jbChangeDeliveryAddress = new JButton(new ImageIcon(getClass().getResource("/erp/img/icon_std_loc.gif")));
        jbChangeDeliveryAddress.setPreferredSize(new Dimension(23, 23));
        jbChangeDeliveryAddress.addActionListener(this);
        jbChangeDeliveryAddress.setToolTipText("Cambiar domicilio de la operación");

        jbChangeAgentSupervisor = new JButton(new ImageIcon(getClass().getResource("/erp/img/icon_std_bp_pay_cash.gif")));
        jbChangeAgentSupervisor.setPreferredSize(new Dimension(23, 23));
        jbChangeAgentSupervisor.addActionListener(this);
        jbChangeAgentSupervisor.setToolTipText("Cambiar agente/supervisor");

        jbSetDeliveryDate = new JButton(miClient.getImageIcon(SLibConstants.ICON_DOC_DELIVERY));
        jbSetDeliveryDate.setPreferredSize(new Dimension(23, 23));
        jbSetDeliveryDate.addActionListener(this);
        jbSetDeliveryDate.setToolTipText("Actualizar fechas de entrega del documento");
        
        jbChangeDpsDate = new JButton(miClient.getImageIcon(SLibConstants.ICON_GUI_CAL));
        jbChangeDpsDate.setPreferredSize(new Dimension(23, 23));
        jbChangeDpsDate.addActionListener(this);
        jbChangeDpsDate.setToolTipText("Cambiar fecha del documento");

        jbSetReferenceCommissions = new JButton(new ImageIcon(getClass().getResource("/erp/img/icon_std_money_in.gif")));
        jbSetReferenceCommissions.setPreferredSize(new Dimension(23, 23));
        jbSetReferenceCommissions.addActionListener(this);
        jbSetReferenceCommissions.setToolTipText("Actualizar referencia comisiones");

        jbViewNotes = new JButton(miClient.getImageIcon(SLibConstants.ICON_NOTES));
        jbViewNotes.setPreferredSize(new Dimension(23, 23));
        jbViewNotes.addActionListener(this);
        jbViewNotes.setToolTipText("Ver notas del documento");

        jbViewLinks = new JButton(miClient.getImageIcon(SLibConstants.ICON_LINK));
        jbViewLinks.setPreferredSize(new Dimension(23, 23));
        jbViewLinks.addActionListener(this);
        jbViewLinks.setToolTipText("Ver vínculos del documento");

        jbViewContractAnalysis = new JButton(miClient.getImageIcon(SLibConstants.ICON_CONTRACT_ANALYSIS));
        jbViewContractAnalysis.setPreferredSize(new Dimension(23, 23));
        jbViewContractAnalysis.addActionListener(this);
        jbViewContractAnalysis.setToolTipText("Ver detalles de vínculos");
        
        jbRevertLinks = new JButton(miClient.getImageIcon(SLibConstants.ICON_DOC_LINK_NO));
        jbRevertLinks.setPreferredSize(new Dimension(23, 23));
        jbRevertLinks.addActionListener(this);
        jbRevertLinks.setToolTipText("Mover vínculos de movimientos de almacén a pedidos");

        jbViewAccountingRecord = new JButton(miClient.getImageIcon(SLibConstants.ICON_QUERY_REC));
        jbViewAccountingRecord.setPreferredSize(new Dimension(23, 23));
        jbViewAccountingRecord.addActionListener(this);
        jbViewAccountingRecord.setToolTipText("Ver póliza contable");

        jbViewAccountingDetailsDps = new JButton(miClient.getImageIcon(SLibConstants.ICON_QUERY_DOC));
        jbViewAccountingDetailsDps.setPreferredSize(new Dimension(23, 23));
        jbViewAccountingDetailsDps.addActionListener(this);
        jbViewAccountingDetailsDps.setToolTipText("Ver movimientos documento");

        jbViewAccountingDetailsBizPartner = new JButton(miClient.getImageIcon(SLibConstants.ICON_QUERY_BP));
        jbViewAccountingDetailsBizPartner.setPreferredSize(new Dimension(23, 23));
        jbViewAccountingDetailsBizPartner.addActionListener(this);
        jbViewAccountingDetailsBizPartner.setToolTipText("Ver movimientos asociado de negocios");

        jbPrint = new JButton(miClient.getImageIcon(SLibConstants.ICON_PRINT));
        jbPrint.setPreferredSize(new Dimension(23, 23));
        jbPrint.addActionListener(this);
        jbPrint.setToolTipText("Imprimir documento");

        jbPrintByRange = new JButton(new ImageIcon(getClass().getResource("/erp/img/icon_std_print_many.gif")));
        jbPrintByRange.setPreferredSize(new Dimension(23, 23));
        jbPrintByRange.addActionListener(this);
        jbPrintByRange.setToolTipText("Imprimir varios documentos");

        jbPrintAcknowledgmentCancellation = new JButton(miClient.getImageIcon(SLibConstants.ICON_PRINT_ACK_CAN));
        jbPrintAcknowledgmentCancellation.setPreferredSize(new Dimension(23, 23));
        jbPrintAcknowledgmentCancellation.addActionListener(this);
        jbPrintAcknowledgmentCancellation.setToolTipText("Imprimir acuse de cancelación");

        jbPrintPhotoInvoice = new JButton(miClient.getImageIcon(SLibConstants.ICON_PRINT_PHOTO));
        jbPrintPhotoInvoice.setPreferredSize(new Dimension(23, 23));
        jbPrintPhotoInvoice.addActionListener(this);
        jbPrintPhotoInvoice.setToolTipText("Imprimir foto factura");
        
        jbPrintEnglish = new JButton(miClient.getImageIcon(SLibConstants.ICON_PRINT_PHOTO));
        jbPrintEnglish.setPreferredSize(new Dimension(23, 23));
        jbPrintEnglish.addActionListener(this);
        jbPrintEnglish.setToolTipText("Imprimir documento en inglés");

        jbPrintContractKgAsTon = new JButton(miClient.getImageIcon(SLibConstants.ICON_PRINT));
        jbPrintContractKgAsTon.setPreferredSize(new Dimension(23, 23));
        jbPrintContractKgAsTon.addActionListener(this);
        jbPrintContractKgAsTon.setToolTipText("Imprimir documento (ton)");

        jbPrintContractMoves = new JButton(new ImageIcon(getClass().getResource("/erp/img/icon_std_print_moves.gif")));
        jbPrintContractMoves.setPreferredSize(new Dimension(23, 23));
        jbPrintContractMoves.addActionListener(this);
        jbPrintContractMoves.setToolTipText("Imprimir movimientos de contrato");

        jbPrintOrderGoods = new JButton(miClient.getImageIcon(SLibConstants.ICON_PRINT_ORDER));
        jbPrintOrderGoods.setPreferredSize(new Dimension(23, 23));
        jbPrintOrderGoods.addActionListener(this);
        jbPrintOrderGoods.setToolTipText("Imprimir orden de salida de almacén");

        jbShowCfdiXml = new JButton(new ImageIcon(getClass().getResource("/erp/img/icon-file-xml.png")));
        jbShowCfdiXml.setPreferredSize(new Dimension(23, 23)); 
        jbShowCfdiXml.addActionListener(this);
        jbShowCfdiXml.setToolTipText("Ver XML del CFDI del comprobante");
        
        jbGetCfdiXml = new JButton(miClient.getImageIcon(SLibConstants.ICON_DOC_XML));
        jbGetCfdiXml.setPreferredSize(new Dimension(23, 23));
        jbGetCfdiXml.addActionListener(this);
        jbGetCfdiXml.setToolTipText("Obtener XML del CFDI del comprobante");
        
        jbShowDocPdf = new JButton(new ImageIcon(getClass().getResource("/erp/img/icon-file-pdf.png")));
        jbShowDocPdf.setPreferredSize(new Dimension(23, 23)); 
        jbShowDocPdf.addActionListener(this);
        jbShowDocPdf.setToolTipText("Ver PDF del comprobante");
        
        jbGetDocPdf = new JButton(miClient.getImageIcon(SLibConstants.ICON_DOC_TYPE));
        jbGetDocPdf.setPreferredSize(new Dimension(23, 23));
        jbGetDocPdf.addActionListener(this);
        jbGetDocPdf.setToolTipText("Obtener PDF del comprobante");
        
        jbGetAcknowledgmentCancellation = new JButton(miClient.getImageIcon(SLibConstants.ICON_DOC_XML_CANCEL));
        jbGetAcknowledgmentCancellation.setPreferredSize(new Dimension(23, 23));
        jbGetAcknowledgmentCancellation.addActionListener(this);
        jbGetAcknowledgmentCancellation.setToolTipText("Obtener XML del acuse de cancelación del CFDI");

        jbSignXml = new JButton(miClient.getImageIcon(SLibConstants.ICON_DOC_XML_SIGN));
        jbSignXml.setPreferredSize(new Dimension(23, 23));
        jbSignXml.addActionListener(this);
        jbSignXml.setToolTipText("Timbrar CFDI");

        jbValidateCfdi = new JButton(new ImageIcon(getClass().getResource("/erp/img/icon_std_ok.gif")));
        jbValidateCfdi.setPreferredSize(new Dimension(23, 23));
        jbValidateCfdi.addActionListener(this);
        jbValidateCfdi.setToolTipText("Validar timbrado o cancelación del CFDI");

        jbGetCfdiStatus = new JButton(new ImageIcon(getClass().getResource("/erp/img/icon_std_query.gif")));
        jbGetCfdiStatus.setPreferredSize(new Dimension(23, 23));
        jbGetCfdiStatus.addActionListener(this);
        jbGetCfdiStatus.setToolTipText("Consultar estatus SAT del CFDI");

        jbSendByEmail = new JButton(new javax.swing.ImageIcon(getClass().getResource("/erp/img/icon_std_mail.gif")));
        jbSendByEmail.setPreferredSize(new Dimension(23, 23));
        jbSendByEmail.addActionListener(this);
        jbSendByEmail.setToolTipText("Enviar documento vía mail");

        jbRestoreCfdStamped = new JButton(new ImageIcon(getClass().getResource("/erp/img/icon_std_insert.gif")));
        jbRestoreCfdStamped.setPreferredSize(new Dimension(23, 23));
        jbRestoreCfdStamped.addActionListener(this);
        jbRestoreCfdStamped.setToolTipText("Insertar XML timbrado del CFDI");

        jbRestoreCfdCancelAck = new JButton(new ImageIcon(getClass().getResource("/erp/img/icon_std_insert_annul.gif")));
        jbRestoreCfdCancelAck.setPreferredSize(new Dimension(23, 23));
        jbRestoreCfdCancelAck.addActionListener(this);
        jbRestoreCfdCancelAck.setToolTipText("Insertar PDF del acuse de cancelación del CFDI");

        jbResetPacFlags = new JButton(new ImageIcon(getClass().getResource("/erp/img/icon_std_action.gif")));
        jbResetPacFlags.setPreferredSize(new Dimension(23, 23));
        jbResetPacFlags.addActionListener(this);
        jbResetPacFlags.setToolTipText("Limpiar inconsistencias de timbrado o cancelación del CFDI");
        
        // Check availability of web app for purchasing authorization:
        if (mbIsCatPurchase) {
            try {
                String sAuxAuthWebConfig = SCfgUtils.getParamValue(miClient.getSession().getStatement(), SDataConstantsSys.CFG_PARAM_TRN_DPS_AUTH_WEB);
                mbIsAuthWebPurchasing = SLibUtils.parseInt(sAuxAuthWebConfig) == SDataConstantsSys.CFG_PARAM_TRN_DPS_AUTH_WEB_ACT;
            } 
            catch (Exception e) {
                SLibUtilities.renderException(this, e);
            }
        }
        
        // Enable SWAP Services:
        if (mbIsCatPurchase && (mbIsDocOrders || mbIsDocInvoices || mbIsDocCreditNotes)) { // purchase orders, invoices and credit notes only!
            boolean isLinkUp = (boolean) miClient.getSwapServicesSetting(SSwapConsts.CFG_NVP_LINK_UP);
            
            mbSwapServicesLinkUp = isLinkUp && mbIsDocOrders;
            
            if (mbSwapServicesLinkUp) {
                jbExportDataToSwapServices = SGridUtils.createButton(new ImageIcon(getClass().getResource("/erp/img/icon_std_move_up_ind.gif")),
                    "Exportar registros '" + SSwapUtils.translateSyncType(SSyncType.PUR_ORDER, SLibConsts.LAN_ISO639_ES) + "' a " + SSwapConsts.SWAP_SERVICES, this);

                addTaskBarUpperSeparator();
                addTaskBarUpperComponent(jbExportDataToSwapServices);
            }
            
            mbSwapDataProcessing = isLinkUp && (mbIsDocInvoices || mbIsDocCreditNotes);
        }

        if (mbIsAuthWebPurchasing) {
            if (mbIsDocOrders) {
                jbAuthWebUpldSupportFiles = new JButton(new ImageIcon(getClass().getResource("/erp/img/icon_std_doc_add_ora.gif")));
                jbAuthWebUpldSupportFiles.setPreferredSize(new Dimension(23, 23));
                jbAuthWebUpldSupportFiles.addActionListener(this);
                jbAuthWebUpldSupportFiles.setToolTipText("Cargar archivos de soporte de la orden");

                jbAuthWebStartAuth = new JButton(new ImageIcon(getClass().getResource("/erp/img/icon_std_move_up_ora.gif")));
                jbAuthWebStartAuth.setPreferredSize(new Dimension(23, 23));
                jbAuthWebStartAuth.addActionListener(this);
                jbAuthWebStartAuth.setToolTipText("Iniciar autorización de la orden en app web");

                jbAuthWebViewAuthLog = new JButton(new ImageIcon(getClass().getResource("/erp/img/icon_std_upl_notes_ora.gif")));
                jbAuthWebViewAuthLog.setPreferredSize(new Dimension(23, 23));
                jbAuthWebViewAuthLog.addActionListener(this);
                jbAuthWebViewAuthLog.setToolTipText("Ver estatus de autorización de la orden en app web");

                jbAuthWebDnldSupportFiles = new JButton(new ImageIcon(getClass().getResource("/erp/img/icon_std_doc_down_ora.gif")));
                jbAuthWebDnldSupportFiles.setPreferredSize(new Dimension(23, 23));
                jbAuthWebDnldSupportFiles.addActionListener(this);
                jbAuthWebDnldSupportFiles.setToolTipText("Descargar archivos de soporte de la orden");

                jbAuthWebClearSupportFiles = new JButton(new ImageIcon(getClass().getResource("/erp/img/icon_std_doc_rem_ora.gif")));
                jbAuthWebClearSupportFiles.setPreferredSize(new Dimension(23, 23));
                jbAuthWebClearSupportFiles.addActionListener(this);
                jbAuthWebClearSupportFiles.setToolTipText("Eliminar archivos de soporte de la orden");

                jbAuthWebAnnullAuth = new JButton(new ImageIcon(getClass().getResource("/erp/img/icon_std_move_down_red.jpg")));
                jbAuthWebAnnullAuth.setPreferredSize(new Dimension(23, 23));
                jbAuthWebAnnullAuth.addActionListener(this);
                jbAuthWebAnnullAuth.setToolTipText("Anular autorización de la orden en app web");

                jbAuthWebForceCheckStatus = new JButton(new ImageIcon(getClass().getResource("/erp/img/icon_std_doc_doub_check.gif")));
                jbAuthWebForceCheckStatus.setPreferredSize(new Dimension(23, 23));
                jbAuthWebForceCheckStatus.addActionListener(this);
                jbAuthWebForceCheckStatus.setToolTipText("Verificar estatus de autorización de la orden en app web");
                
                jbAuthWebViewAuthComments = new JButton(new ImageIcon(getClass().getResource("/erp/img/icon_std_auth_notes_ora.gif")));
                jbAuthWebViewAuthComments.setPreferredSize(new Dimension(23, 23));
                jbAuthWebViewAuthComments.addActionListener(this);
                jbAuthWebViewAuthComments.setToolTipText("Ver historial de autorización de la orden en app web");
                
                jbAuthWebDnldAllFiles = new JButton(new ImageIcon(getClass().getResource("/erp/img/icon_std_doc_down.gif")));
                jbAuthWebDnldAllFiles.setPreferredSize(new Dimension(23, 23));
                jbAuthWebDnldAllFiles.addActionListener(this);
                jbAuthWebDnldAllFiles.setToolTipText("Descargar todos los archivos vinculados a la orden");
                
                jbAuthWebUpdateData = new JButton(new ImageIcon(getClass().getResource("/erp/img/icon_std_edit.gif")));
                jbAuthWebUpdateData.setPreferredSize(new Dimension(23, 23));
                jbAuthWebUpdateData.addActionListener(this);
                jbAuthWebUpdateData.setToolTipText("Modificar fecha / uso CFDI de la orden");
            }
            
            if (mbIsDocInvoices) {
                jbAuthWebViewAuthComments = new JButton(new ImageIcon(getClass().getResource("/erp/img/icon_std_auth_notes_ora.gif")));
                jbAuthWebViewAuthComments.setPreferredSize(new Dimension(23, 23));
                jbAuthWebViewAuthComments.addActionListener(this);
                jbAuthWebViewAuthComments.setToolTipText("Ver historial de autorización de la factura en app web");
                
                jbAuthWebDnldAllFiles = new JButton(new ImageIcon(getClass().getResource("/erp/img/icon_std_doc_down.gif")));
                jbAuthWebDnldAllFiles.setPreferredSize(new Dimension(23, 23));
                jbAuthWebDnldAllFiles.addActionListener(this);
                jbAuthWebDnldAllFiles.setToolTipText("Descargar todos los archivos vinculados a la factura");    
            }
            
            if (mbIsDocCreditNotes) {
                jbAuthWebViewAuthComments = new JButton(new ImageIcon(getClass().getResource("/erp/img/icon_std_auth_notes_ora.gif")));
                jbAuthWebViewAuthComments.setPreferredSize(new Dimension(23, 23));
                jbAuthWebViewAuthComments.addActionListener(this);
                jbAuthWebViewAuthComments.setToolTipText("Ver historial de autorización de la nota de crédito en app web");
            }
        }
        
        moTabFilterUser = new STabFilterUsers(miClient, this);
        moTabFilterUser.removeButtonUser();
        moTabFilterUser.setUserId(mbHasRightAuthor ? miClient.getSession().getUser().getPkUserId() : SDataConstantsSys.UNDEFINED);
        moTabFilterDeleted = new STabFilterDeleted(this);
        moTabFilterDatePeriod = new STabFilterDatePeriod(miClient, this, mbIsEstContracts ? SLibConstants.GUI_DATE_AS_YEAR : SLibConstants.GUI_DATE_AS_YEAR_MONTH);
        moTabFilterDocumentNature = new STabFilterDocumentNature(miClient, this, SDataConstants.TRNU_DPS_NAT);
        moTabFilterFunctionalArea = new STabFilterFunctionalArea(miClient, this);
        moTabFilterDnsDps = new STabFilterDnsDps(miClient, this);
        
        if (mbIsDocOrders || mbIsDocInvoices || mbIsDocCreditNotes) {
            int type = mbIsDocOrders || mbIsDocInvoices ? SDataConstants.TRNX_DPS_PEND_LINK : SDataConstants.TRNX_DPS_PEND_ADJ;
            moDialogDpsFinder = new SDialogDpsFinder(miClient, type);
        }

        addTaskBarUpperComponent(jbAnnul);
        addTaskBarUpperSeparator();
        addTaskBarUpperComponent(jbCopy);
        addTaskBarUpperComponent(jbImport);
        addTaskBarUpperComponent(jbImportCfdiWithOutDps);
        addTaskBarUpperComponent(jbImportCfdiWithDps);
        addTaskBarUpperComponent(jbImportMatRequest);
        addTaskBarUpperSeparator();
        
        if (mbIsDocOrders) {
            addTaskBarUpperComponent(jbChangeDpsEntryItem);
            addTaskBarUpperSeparator();
        }
        
        addTaskBarUpperComponent(moTabFilterDeleted);
        addTaskBarUpperSeparator();
        addTaskBarUpperComponent(moTabFilterDatePeriod);
        addTaskBarUpperSeparator();
        addTaskBarUpperComponent(jbChangeDeliveryAddress);
        addTaskBarUpperComponent(jbChangeAgentSupervisor);
        addTaskBarUpperComponent(jbSetDeliveryDate);
        addTaskBarUpperComponent(jbChangeDpsDate);
        addTaskBarUpperSeparator();
        addTaskBarUpperComponent(jbSetReferenceCommissions);
        addTaskBarUpperSeparator();
        addTaskBarUpperComponent(jbViewNotes);
        addTaskBarUpperComponent(jbViewLinks);
        addTaskBarUpperSeparator();
        addTaskBarUpperComponent(jbViewContractAnalysis);
        addTaskBarUpperSeparator();
        addTaskBarUpperComponent(jbRevertLinks);
        addTaskBarUpperSeparator();
        addTaskBarUpperComponent(jbViewAccountingRecord);
        addTaskBarUpperComponent(jbViewAccountingDetailsDps);
        addTaskBarUpperComponent(jbViewAccountingDetailsBizPartner);
        
        if (mbIsAuthWebPurchasing) {
            if (mbIsDocOrders) {
                addTaskBarUpperSeparator();
                addTaskBarUpperComponent(jbAuthWebUpldSupportFiles);
                addTaskBarUpperComponent(jbAuthWebStartAuth);
                addTaskBarUpperComponent(jbAuthWebViewAuthLog);
                addTaskBarUpperComponent(jbAuthWebDnldSupportFiles);
                addTaskBarUpperComponent(jbAuthWebClearSupportFiles);
                addTaskBarUpperComponent(jbAuthWebAnnullAuth);
                addTaskBarUpperComponent(jbAuthWebForceCheckStatus);
                addTaskBarUpperComponent(jbAuthWebViewAuthComments);
                addTaskBarUpperComponent(jbAuthWebDnldAllFiles);
                addTaskBarUpperComponent(jbAuthWebUpdateData);
            }
            
            if (mbIsDocInvoices) {
                addTaskBarUpperSeparator();
                addTaskBarUpperComponent(jbAuthWebViewAuthComments);
                addTaskBarUpperComponent(jbAuthWebDnldAllFiles);
            }
            
            if (mbIsDocCreditNotes) {
                addTaskBarUpperSeparator();
                addTaskBarUpperComponent(jbAuthWebViewAuthComments);
            }
        }
        
        addTaskBarLowerComponent(jbPrint);
        addTaskBarLowerComponent(jbPrintByRange);
        addTaskBarLowerComponent(jbPrintAcknowledgmentCancellation);
        addTaskBarLowerComponent(jbPrintPhotoInvoice);
        addTaskBarLowerComponent(jbPrintEnglish);
        addTaskBarLowerComponent(jbPrintContractKgAsTon);
        addTaskBarLowerComponent(jbPrintContractMoves);
        addTaskBarLowerComponent(jbPrintOrderGoods);
        addTaskBarLowerSeparator();
        addTaskBarLowerComponent(jbShowCfdiXml);
        addTaskBarLowerComponent(jbGetCfdiXml);
        addTaskBarLowerComponent(jbShowDocPdf);
        addTaskBarLowerComponent(jbGetDocPdf);
        addTaskBarLowerComponent(jbGetAcknowledgmentCancellation);
        addTaskBarLowerComponent(jbRestoreCfdStamped);
        addTaskBarLowerComponent(jbRestoreCfdCancelAck);
        addTaskBarLowerSeparator();
        addTaskBarLowerComponent(jbSignXml);
        addTaskBarLowerComponent(jbValidateCfdi);
        addTaskBarLowerComponent(jbResetPacFlags);
        addTaskBarLowerComponent(jbGetCfdiStatus);
        addTaskBarLowerSeparator();
        addTaskBarLowerComponent(jbSendByEmail);
        if (mbSwapServicesLinkUp) {
            addTaskBarLowerComponent(jbExportDataToSwapServices);
        }
        addTaskBarLowerSeparator();
        addTaskBarLowerComponent(moTabFilterUser);
        addTaskBarLowerSeparator();
        addTaskBarLowerComponent(moTabFilterDocumentNature);
        addTaskBarLowerComponent(moTabFilterFunctionalArea);
        addTaskBarLowerComponent(moTabFilterDnsDps);

        jbNew.setEnabled(mbHasRightNew);
        jbEdit.setEnabled(true);
        jbDelete.setEnabled(mbHasRightDelete);
        jbAnnul.setEnabled(mbHasRightAnnul && mbHasRightEdit && (mbIsDocInvoices || mbIsDocCreditNotes));
        jbCopy.setEnabled(mbHasRightNew && !mbIsDocCreditNotes);
        jbImport.setEnabled(mbHasRightNew && moDialogDpsFinder != null);
        jbImportCfdiWithOutDps.setEnabled(mbIsCatPurchase && mbIsDocInvoices);
        jbImportCfdiWithDps.setEnabled(mbIsCatPurchase && (mbIsDocInvoices || mbIsDocCreditNotes));
        jbImportMatRequest.setEnabled(mbIsCatPurchase && !mbIsDocCreditNotes); // las notas de crédito importan facturas, no requisiciones.
        jbChangeDpsEntryItem.setEnabled(mbIsDocOrders);
        jbChangeDeliveryAddress.setEnabled(mbIsCatSales && (mbIsDocInvoices || mbIsDocCreditNotes) && mbHasRightLogistics);
        jbChangeAgentSupervisor.setEnabled(mbIsCatSales && mbIsDocInvoices && mbHasRightLogistics);
        jbSetDeliveryDate.setEnabled(mbIsCatSales && mbIsDocInvoices && mbHasRightLogistics);
        jbChangeDpsDate.setEnabled(mbIsCatSales && mbHasRightAnnul && mbHasRightEdit && (mbIsDocInvoices || mbIsDocCreditNotes));
        jbSetReferenceCommissions.setEnabled(mbIsCatSales && mbIsDocInvoices && mbHasRightEdit);
        jbViewNotes.setEnabled(true);
        jbViewLinks.setEnabled(true);
        jbRevertLinks.setEnabled(mbIsDocInvoices);
        jbViewContractAnalysis.setEnabled(mbIsEstContracts);
        jbViewAccountingRecord.setEnabled(mbIsDocInvoices || mbIsDocCreditNotes);
        jbViewAccountingDetailsDps.setEnabled(mbIsDocInvoices);
        jbViewAccountingDetailsBizPartner.setEnabled(mbIsDocInvoices);
        jbPrint.setEnabled(mbIsDocOrders || mbIsCatSales && (mbIsEstEstimates || mbIsEstContracts || mbIsDocInvoices || mbIsDocCreditNotes) || (mbIsCatPurchase && mbIsEstContracts));
        jbPrintByRange.setEnabled(mbIsCatSales && (mbIsDocInvoices || mbIsDocCreditNotes));
        jbPrintAcknowledgmentCancellation.setEnabled(mbIsCatSales && (mbIsDocInvoices || mbIsDocCreditNotes));
        jbPrintPhotoInvoice.setEnabled(mbIsCatSales && mbIsDocInvoices);
        jbPrintEnglish.setEnabled(mbIsCatSales && ( mbIsDocInvoices || mbIsDocCreditNotes || mbIsEstContracts));
        jbPrintContractKgAsTon.setEnabled((mbIsCatSales || mbIsCatPurchase) && mbIsEstContracts);
        jbPrintContractMoves.setEnabled(mbIsCatSales && mbIsEstContracts);
        jbPrintOrderGoods.setEnabled(mbIsCatSales && mbIsDocOrders);
        jbShowCfdiXml.setEnabled(mbIsDocInvoices || mbIsDocCreditNotes);
        jbGetCfdiXml.setEnabled(mbIsDocInvoices || mbIsDocCreditNotes);
        jbShowDocPdf.setEnabled(mbIsCatPurchase && (mbIsDocInvoices || mbIsDocCreditNotes));
        jbGetDocPdf.setEnabled(mbIsCatPurchase && (mbIsDocInvoices || mbIsDocCreditNotes));
        jbGetAcknowledgmentCancellation.setEnabled(mbIsCatSales && (mbIsDocInvoices || mbIsDocCreditNotes));
        jbSignXml.setEnabled(mbIsCatSales && (mbIsDocInvoices || mbIsDocCreditNotes) && mbHasRightEdit);
        jbValidateCfdi.setEnabled(mbIsCatSales && (mbIsDocInvoices || mbIsDocCreditNotes) && mbHasRightEdit);
        jbGetCfdiStatus.setEnabled((mbIsDocInvoices || mbIsDocCreditNotes) && mbHasRightEdit);
        jbSendByEmail.setEnabled(((mbIsCatSales && (mbIsDocInvoices || mbIsDocCreditNotes)) || (mbIsCatPurchase && mbIsDocOrders)) && mbHasRightEdit);
        jbRestoreCfdStamped.setEnabled(mbIsCatSales && (mbIsDocInvoices || mbIsDocCreditNotes) && mbHasRightEdit);
        jbRestoreCfdCancelAck.setEnabled(mbIsCatSales && (mbIsDocInvoices || mbIsDocCreditNotes) && mbHasRightEdit);
        jbResetPacFlags.setEnabled(mbIsCatSales && (mbIsDocInvoices || mbIsDocCreditNotes) && mbHasRightEdit);
        moTabFilterDnsDps.setVisible(mbIsDocOrders);
        
        if (mbIsAuthWebPurchasing) {
            // just for consistence, buttons are instantiated only if needed
            
            if (mbIsDocOrders) {
                jbAuthWebUpldSupportFiles.setEnabled(true);
                jbAuthWebStartAuth.setEnabled(true);
                jbAuthWebViewAuthLog.setEnabled(true);
                jbAuthWebDnldSupportFiles.setEnabled(true);
                jbAuthWebClearSupportFiles.setEnabled(true);
                jbAuthWebAnnullAuth.setEnabled(true);
                jbAuthWebForceCheckStatus.setEnabled(true);
                jbAuthWebViewAuthComments.setEnabled(true);
                jbAuthWebDnldAllFiles.setEnabled(true);
                jbAuthWebUpdateData.setEnabled(mbHasRightFinUpdateData);
            }
            
            if (mbIsDocInvoices) {
                jbAuthWebViewAuthComments.setEnabled(true);
                jbAuthWebDnldAllFiles.setEnabled(true);
            }
            
            if (mbIsDocCreditNotes) {
                jbAuthWebViewAuthComments.setEnabled(true);
            }
        }

        STableField[] aoKeyFields = new STableField[2];
        STableColumn[] aoTableColumns = null;

        if (mbIsDocInvoices || mbIsDocCreditNotes) {
            aoTableColumns = new STableColumn[(mbSwapDataProcessing) ? 54 : 53]; // extra columns for accounting record and CFD info, and, for purchases & SWAP processing type, document's processing type
        }
        else if (mbIsDocOrders) {
            if (mbIsAuthWebPurchasing) {
                aoTableColumns = new STableColumn[52];
            }
            else {
                aoTableColumns = new STableColumn[46];
            }
        }
        else {
            aoTableColumns = new STableColumn[45];
        }

        int i = 0;
        aoKeyFields[i++] = new STableField(SLibConstants.DATA_TYPE_INTEGER, "d.id_year");
        aoKeyFields[i++] = new STableField(SLibConstants.DATA_TYPE_INTEGER, "d.id_doc");
        for (i = 0; i < aoKeyFields.length; i++) {
            moTablePane.getPrimaryKeyFields().add(aoKeyFields[i]);
        }

        i = 0;
        if (getDpsSortingType() == SDataConstantsSys.CFGS_TP_SORT_BIZ_P_DOC) {
            if (mbIsCatPurchase) {
                if (miClient.getSessionXXX().getParamsErp().getFkSortingSupplierTypeId() == SDataConstantsSys.CFGS_TP_SORT_KEY_NAME) {
                    aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "bpc.bp_key", "Clave proveedor", 50);
                    aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "bp.bp", "Proveedor", 200);
                }
                else {
                    aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "bp.bp", "Proveedor", 200);
                    aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "bpc.bp_key", "Clave proveedor", 50);
                }
                aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "bpb.bpb", "Sucursal proveedor", 75);
            }
            else {
                if (miClient.getSessionXXX().getParamsErp().getFkSortingCustomerTypeId() == SDataConstantsSys.CFGS_TP_SORT_KEY_NAME) {
                    aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "bpc.bp_key", "Clave cliente", 50);
                    aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "bp.bp", "Cliente", 200);
                }
                else {
                    aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "bp.bp", "Cliente", 200);
                    aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "bpc.bp_key", "Clave cliente", 50);
                }
                aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "bpb.bde pb", "Sucursal cliente", 75);
            }

            aoTableColumns[i] = new STableColumn(SLibConstants.DATA_TYPE_INTEGER, "f_ico", "Estatus", STableConstants.WIDTH_ICON);
            aoTableColumns[i++].setCellRenderer(miClient.getSessionXXX().getFormatters().getTableCellRendererIcon());
            aoTableColumns[i] = new STableColumn(SLibConstants.DATA_TYPE_INTEGER, "f_ico_xml", "XML", STableConstants.WIDTH_ICON);
            aoTableColumns[i++].setCellRenderer(miClient.getSessionXXX().getFormatters().getTableCellRendererIcon());
            if (mbIsDocInvoices || mbIsDocCreditNotes) {
                aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "x.can_st", "Estatus cancelación", 35);
            }
            aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "dt.code", "Tipo documento", STableConstants.WIDTH_CODE_DOC);
            aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "f_num", "Folio documento", STableConstants.WIDTH_DOC_NUM);
            aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "d.num_ref", "Ref documento", STableConstants.WIDTH_DOC_NUM_REF);
            aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_DATE, "d.dt", "Fecha documento", STableConstants.WIDTH_DATE);
            aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "f_cob_code", "Sucursal empresa", STableConstants.WIDTH_CODE_COB);
            aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_DATE, "d.dt_doc_delivery_n", "Entrega programada", STableConstants.WIDTH_DATE);
        }
        else {
            aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "dt.code", "Tipo documento", STableConstants.WIDTH_CODE_DOC);
            aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "f_num", "Folio documento", STableConstants.WIDTH_DOC_NUM);
            aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "d.num_ref", "Ref documento", STableConstants.WIDTH_DOC_NUM_REF);
            aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_DATE, "d.dt", "Fecha documento", STableConstants.WIDTH_DATE);
            aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "f_cob_code", "Sucursal empresa", STableConstants.WIDTH_CODE_COB);
            aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_DATE, "d.dt_doc_delivery_n", "Entrega programada", STableConstants.WIDTH_DATE);
            aoTableColumns[i] = new STableColumn(SLibConstants.DATA_TYPE_INTEGER, "f_ico", "Estatus", STableConstants.WIDTH_ICON);
            aoTableColumns[i++].setCellRenderer(miClient.getSessionXXX().getFormatters().getTableCellRendererIcon());
            aoTableColumns[i] = new STableColumn(SLibConstants.DATA_TYPE_INTEGER, "f_ico_xml", "CFD", STableConstants.WIDTH_ICON);
            aoTableColumns[i++].setCellRenderer(miClient.getSessionXXX().getFormatters().getTableCellRendererIcon());
            
            if (mbIsDocInvoices || mbIsDocCreditNotes) {
                aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "x.can_st", "Estatus cancelación", 35);
            }

            if (mbIsCatPurchase) {
                if (miClient.getSessionXXX().getParamsErp().getFkSortingSupplierTypeId() == SDataConstantsSys.CFGS_TP_SORT_KEY_NAME) {
                    aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "bpc.bp_key", "Clave proveedor", 50);
                    aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "bp.bp", "Proveedor", 200);
                }
                else {
                    aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "bp.bp", "Proveedor", 200);
                    aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "bpc.bp_key", "Clave proveedor", 50);
                }
                aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "bpb.bpb", "Sucursal proveedor", 75);
            }
            else {
                if (miClient.getSessionXXX().getParamsErp().getFkSortingCustomerTypeId() == SDataConstantsSys.CFGS_TP_SORT_KEY_NAME) {
                    aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "bpc.bp_key", "Clave cliente", 50);
                    aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "bp.bp", "Cliente", 200);
                }
                else {
                    aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "bp.bp", "Cliente", 200);
                    aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "bpc.bp_key", "Clave cliente", 50);
                }
                aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "bpb.bpb", "Sucursal cliente", 75);
            }
            
            if (mbIsDocOrders) {
                if (mbIsAuthWebPurchasing) {
                    aoTableColumns[i] = new STableColumn(SLibConstants.DATA_TYPE_INTEGER, "f_priority", "Prioridad", STableConstants.WIDTH_ICON);
                    aoTableColumns[i++].setCellRenderer(miClient.getSessionXXX().getFormatters().getTableCellRendererIcon());
                    aoTableColumns[i] = new STableColumn(SLibConstants.DATA_TYPE_INTEGER, "f_files", "Soportes de pedidos", STableConstants.WIDTH_ICON);
                    aoTableColumns[i++].setCellRenderer(miClient.getSessionXXX().getFormatters().getTableCellRendererIcon());
                    aoTableColumns[i] = new STableColumn(SLibConstants.DATA_TYPE_INTEGER, "f_send", "Enviado aut. app web", STableConstants.WIDTH_ICON);
                    aoTableColumns[i++].setCellRenderer(miClient.getSessionXXX().getFormatters().getTableCellRendererIcon());
                    aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "f_stat_auth", "Autorización app web.", STableConstants.WIDTH_ITEM);
                    aoTableColumns[i] = new STableColumn(SLibConstants.DATA_TYPE_INTEGER, "f_ico_send_warn", "Estatus de envío", STableConstants.WIDTH_ICON);
                    aoTableColumns[i++].setCellRenderer(miClient.getSessionXXX().getFormatters().getTableCellRendererIcon());
                    aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "f_user_in_turn", "Usr. turno", STableConstants.WIDTH_USER);
                }
                
                aoTableColumns[i] = new STableColumn(SLibConstants.DATA_TYPE_INTEGER, "f_status", "Autorización", STableConstants.WIDTH_ICON);
                aoTableColumns[i++].setCellRenderer(miClient.getSessionXXX().getFormatters().getTableCellRendererIcon());
            }
        }

        aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_DOUBLE, "d.stot_cur_r", "Subtotal mon $", STableConstants.WIDTH_VALUE_2X);
        aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_DOUBLE, "d.tax_charged_cur_r", "Impto tras mon $", STableConstants.WIDTH_VALUE);
        aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_DOUBLE, "d.tax_retained_cur_r", "Impto ret mon $", STableConstants.WIDTH_VALUE);
        aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_DOUBLE, "d.tot_cur_r", "Total mon $", STableConstants.WIDTH_VALUE_2X);
        aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "f_cur_key", "Moneda", STableConstants.WIDTH_CURRENCY_KEY);
        aoTableColumns[i] = new STableColumn(SLibConstants.DATA_TYPE_DOUBLE, "d.exc_rate", "T cambio", STableConstants.WIDTH_EXCHANGE_RATE);
        aoTableColumns[i++].setCellRenderer(miClient.getSessionXXX().getFormatters().getTableCellRendererExchangeRate());
        aoTableColumns[i] = new STableColumn(SLibConstants.DATA_TYPE_DOUBLE, "d.stot_r", "Subtotal $", STableConstants.WIDTH_VALUE_2X);
        aoTableColumns[i++].setSumApplying(true);
        aoTableColumns[i] = new STableColumn(SLibConstants.DATA_TYPE_DOUBLE, "d.tax_charged_r", "Impto tras $", STableConstants.WIDTH_VALUE);
        aoTableColumns[i++].setSumApplying(true);
        aoTableColumns[i] = new STableColumn(SLibConstants.DATA_TYPE_DOUBLE, "d.tax_retained_r", "Impto ret $", STableConstants.WIDTH_VALUE);
        aoTableColumns[i++].setSumApplying(true);
        aoTableColumns[i] = new STableColumn(SLibConstants.DATA_TYPE_DOUBLE, "d.tot_r", "Total $", STableConstants.WIDTH_VALUE_2X);
        aoTableColumns[i++].setSumApplying(true);
        aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "f_cur_key_local", "Moneda local", STableConstants.WIDTH_CURRENCY_KEY);
        aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "d.comms_ref", "Ref comercial", STableConstants.WIDTH_DOC_NUM_REF);
        aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "f_dn_code", "Naturaleza documento", STableConstants.WIDTH_CODE_DOC);
        aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "f_func_code", "Área funcional", STableConstants.WIDTH_CODE_DOC);
        aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "f_func_sub_code", "Subárea funcional", STableConstants.WIDTH_CODE_DOC);
        aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "_pay_method", "Método pago", STableConstants.WIDTH_CODE_DOC);
        aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "_pay_way", "Forma pago", STableConstants.WIDTH_CODE_DOC);
        aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "f_concept", "Concepto documento", 200);
        aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "f_mfg_ord", "Orden producción", STableConstants.WIDTH_DOC_NUM);
        aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_BOOLEAN, "d.b_copy", "Copia", STableConstants.WIDTH_BOOLEAN);
        aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_BOOLEAN, "d.b_audit", "Auditado", STableConstants.WIDTH_BOOLEAN);
        aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_BOOLEAN, "d.b_link", "Vinculado", STableConstants.WIDTH_BOOLEAN);
        aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "ul.usr", "Usr. vinculación", STableConstants.WIDTH_USER);
        aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_DATE_TIME, "d.ts_link", "Vinculación", STableConstants.WIDTH_DATE_TIME);
        aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_BOOLEAN, "d.b_close", "Cerrado surtido", STableConstants.WIDTH_BOOLEAN);
        aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "uc.usr", "Usr. cierre surtido", STableConstants.WIDTH_USER);
        aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_DATE_TIME, "d.ts_close", "Cierre surtido", STableConstants.WIDTH_DATE_TIME);

        if (mbIsDocInvoices || mbIsDocCreditNotes) {
            if (mbSwapDataProcessing) {
                aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "f_prc_type", "Caso documento", 50);
            }
            
            aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "f_ord_num", "Pedidos", STableConstants.WIDTH_DOC_NUM);
            aoTableColumns[i] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "f_rper", "Período póliza", STableConstants.WIDTH_YEAR_PERIOD);
            aoTableColumns[i++].setCellRenderer(miClient.getSessionXXX().getFormatters().getTableCellRendererDefaultColorBlueDark());
            aoTableColumns[i] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "f_rbkc_code", "Centro contable", STableConstants.WIDTH_CODE_COB);
            aoTableColumns[i++].setCellRenderer(miClient.getSessionXXX().getFormatters().getTableCellRendererDefaultColorBlueDark());
            aoTableColumns[i] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "f_rbpb_code", "Sucursal empresa", STableConstants.WIDTH_CODE_COB);
            aoTableColumns[i++].setCellRenderer(miClient.getSessionXXX().getFormatters().getTableCellRendererDefaultColorBlueDark());
            aoTableColumns[i] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "f_rnum", "Folio póliza", STableConstants.WIDTH_RECORD_NUM);
            aoTableColumns[i++].setCellRenderer(miClient.getSessionXXX().getFormatters().getTableCellRendererDefaultColorBlueDark());
            aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "xu.usr", "Usr. timbrado/cancelación", STableConstants.WIDTH_USER);
            aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_DATE_TIME, "x.ts_prc", "Timbrado/cancelación", STableConstants.WIDTH_DATE_TIME);
        }

        aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_BOOLEAN, "d.b_del", "Eliminado", STableConstants.WIDTH_BOOLEAN);
        aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "un.usr", "Usr. creación", STableConstants.WIDTH_USER);
        aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_DATE_TIME, "d.ts_new", "Creación", STableConstants.WIDTH_DATE_TIME);
        aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "ue.usr", "Usr. modificación", STableConstants.WIDTH_USER);
        aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_DATE_TIME, "d.ts_edit", "Modificación", STableConstants.WIDTH_DATE_TIME);
        aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_STRING, "ud.usr", "Usr. eliminación", STableConstants.WIDTH_USER);
        aoTableColumns[i++] = new STableColumn(SLibConstants.DATA_TYPE_DATE_TIME, "d.ts_del", "Eliminación", STableConstants.WIDTH_DATE_TIME);

        for (i = 0; i < aoTableColumns.length; i++) {
            moTablePane.addTableColumn(aoTableColumns[i]);
        }

        SFormUtilities.createActionMap(this, this, "publicActionPrint", "print", KeyEvent.VK_P, KeyEvent.CTRL_DOWN_MASK);
        setIsSummaryApplying(true);

        mvSuscriptors.add(mnTabType);
        mvSuscriptors.add(SDataConstants.BPSU_BP);
        mvSuscriptors.add(SDataConstants.BPSU_BP_CT);
        mvSuscriptors.add(SDataConstants.BPSU_BPB);
        mvSuscriptors.add(SDataConstants.TRNX_DPS_AUDIT_PEND);
        mvSuscriptors.add(SDataConstants.TRNX_DPS_AUDITED);
        mvSuscriptors.add(SDataConstants.USRU_USR);
        mvSuscriptors.add(SDataConstants.TRN_CFD);
        mvSuscriptors.add(SModConsts.TRN_MAT_REQ);
        mvSuscriptors.add(SModConsts.TRNX_MAT_REQ_PEND_SUP);
        mvSuscriptors.add(SModConsts.TRNX_MAT_REQ_PEND_PUR);
        mvSuscriptors.add(SModConsts.TRNX_MAT_REQ_ACC);

        populateTable();
    }

    private int getDpsSortingType() {
        int type = SLibConstants.UNDEFINED;

        if (mbIsCatPurchase && (mbIsDocInvoices || mbIsDocCreditNotes)) {
            type = miClient.getSessionXXX().getParamsErp().getFkSortingDpsSupplierTypeId();
        }
        else {
            type = miClient.getSessionXXX().getParamsErp().getFkSortingDpsCustomerTypeId();
        }

        return type;
    }

    private int[] getDpsTypeKey() {
        int[] key = null;

        switch (mnTabTypeAux02) {
            case SDataConstantsSys.TRNX_TP_DPS_EST_EST:
                key = mbIsCatPurchase ? SDataConstantsSys.TRNU_TP_DPS_PUR_EST : SDataConstantsSys.TRNU_TP_DPS_SAL_EST;
                break;
            case SDataConstantsSys.TRNX_TP_DPS_EST_CON:
                key = mbIsCatPurchase ? SDataConstantsSys.TRNU_TP_DPS_PUR_CON : SDataConstantsSys.TRNU_TP_DPS_SAL_CON;
                break;
            case SDataConstantsSys.TRNX_TP_DPS_ORD:
                key = mbIsCatPurchase ? SDataConstantsSys.TRNU_TP_DPS_PUR_ORD : SDataConstantsSys.TRNU_TP_DPS_SAL_ORD;
                break;
            case SDataConstantsSys.TRNX_TP_DPS_DOC:
                key = mbIsCatPurchase ? SDataConstantsSys.TRNU_TP_DPS_PUR_INV : SDataConstantsSys.TRNU_TP_DPS_SAL_INV;
                break;
            case SDataConstantsSys.TRNX_TP_DPS_ADJ:
                key = mbIsCatPurchase ? SDataConstantsSys.TRNU_TP_DPS_PUR_CN : SDataConstantsSys.TRNU_TP_DPS_SAL_CN;
                break;
            default:
                miClient.showMsgBoxWarning(SLibConstants.MSG_ERR_UTIL_UNKNOWN_OPTION);
        }

        return key;
    }

    private int[] getDpsClassPreviousKey() {
        int[] key = null;

        switch (mnTabTypeAux02) {
            case SDataConstantsSys.TRNX_TP_DPS_ORD:
                key = mbIsCatPurchase ? SDataConstantsSys.TRNS_CL_DPS_PUR_EST : SDataConstantsSys.TRNS_CL_DPS_SAL_EST;
                break;
            case SDataConstantsSys.TRNX_TP_DPS_DOC:
                key = mbIsCatPurchase ? SDataConstantsSys.TRNS_CL_DPS_PUR_ORD : SDataConstantsSys.TRNS_CL_DPS_SAL_ORD;
                break;
            case SDataConstantsSys.TRNX_TP_DPS_ADJ:
                key = mbIsCatPurchase ? SDataConstantsSys.TRNS_CL_DPS_PUR_DOC : SDataConstantsSys.TRNS_CL_DPS_SAL_DOC;
                break;
            default:
                miClient.showMsgBoxWarning(SLibConstants.MSG_ERR_UTIL_UNKNOWN_OPTION);
        }

        return key;
    }
    
    private boolean isRowSelected() {
        if (moTablePane.getSelectedTableRow() == null || moTablePane.getSelectedTableRow().getIsSummary()) {
//            miClient.showMsgBoxInformation(SLibConstants.MSG_ERR_GUI_ROW_UNDEF);
            return false;
        }
        return true;
    }

    @Override
    public void actionNew() {
        if (jbNew.isEnabled()) {
            miClient.getGuiModule(mnModule).setFormComplement(new Object[] { getDpsTypeKey() });
            if (miClient.getGuiModule(mnModule).showForm(mnTabType, null) == SLibConstants.DB_ACTION_SAVE_OK) {
                miClient.getGuiModule(mnModule).refreshCatalogues(mnTabType);
                SDataUtilities.showDpsRecord(miClient, (SDataDps) miClient.getGuiModule(mnModule).getRegistry());
            }
        }
    }

    @Override
    public void actionEdit() {
       if (jbEdit.isEnabled()) {
           if (isRowSelected()) {
                miClient.getGuiModule(mnModule).setFormComplement(new Object[] { getDpsTypeKey() });
                miClient.getGuiModule(mnModule).setCurrentUserPrivilegeLevel(mbHasRightEdit ? SUtilConsts.LEV_AUTHOR : SUtilConsts.LEV_READ);

                if (miClient.getGuiModule(mnModule).showForm(mnTabType, moTablePane.getSelectedTableRow().getPrimaryKey()) == SLibConstants.DB_ACTION_SAVE_OK) {
                    miClient.getGuiModule(mnModule).refreshCatalogues(mnTabType);
                    
                    SDataRegistry registry = miClient.getGuiModule(mnModule).getRegistry();
                    
                    if (registry instanceof SDataDps) {
                        SDataUtilities.showDpsRecord(miClient, (SDataDps) registry);
                    }
                    else if (registry instanceof SDataMinorChangesDps) {
                        SDataDps dps = (SDataDps) SDataUtilities.readRegistry(miClient, SDataConstants.TRN_DPS, moTablePane.getSelectedTableRow().getPrimaryKey(), SLibConstants.EXEC_MODE_SILENT);
                        
                        if (dps.getDbmsDataCfd() != null) {
                            try {
                                SCfdUtils.printCfd(miClient, dps.getDbmsDataCfd(), SLibConstants.UNDEFINED, SDataConstantsPrint.PRINT_MODE_PDF_FILE, 1, false);
                            }
                            catch (Exception e) {
                                SLibUtilities.renderException(this, e);
                            }
                        }
                    }
                }
            }
        }
    }

    @Override
    public void actionDelete() {
       if (jbDelete.isEnabled()) {
            if (isRowSelected()) {
                if (miClient.showMsgBoxConfirm(SLibConstants.MSG_CNF_REG_DELETE) == JOptionPane.YES_OPTION) {
                    if (miClient.getGuiModule(mnModule).deleteRegistry(mnTabType, moTablePane.getSelectedTableRow().getPrimaryKey()) == SLibConstants.DB_ACTION_DELETE_OK) {
                        miClient.getGuiModule(mnModule).refreshCatalogues(mnTabType);
                    }
                }
            }
        }
    }

    private void actionAnnul() throws Exception {
        SDataDps dps = null;
        SGuiParams params = null;
        boolean annul = true;

        if (jbAnnul.isEnabled()) {
            if (isRowSelected()) {
                if (miClient.showMsgBoxConfirm(SLibConstants.MSG_CNF_REG_ANNUL) == JOptionPane.YES_OPTION) {
                    dps = (SDataDps) SDataUtilities.readRegistry(miClient, SDataConstants.TRN_DPS, moTablePane.getSelectedTableRow().getPrimaryKey(), SLibConstants.EXEC_MODE_SILENT);

                    if (dps.getDbmsDataCfd() != null && dps.getDbmsDataCfd().isCfdi()) {
                        annul = false;
                        params = new SGuiParams();

                        if (dps.getDbmsDataCfd().isStamped()) {
                            if (moDialogAnnulCfdi == null) {
                                moDialogAnnulCfdi = new SDialogAnnulCfdi(miClient);
                            }
                            
                            moDialogAnnulCfdi.formReset();
                            moDialogAnnulCfdi.formRefreshCatalogues();
                            moDialogAnnulCfdi.setValue(SGuiConsts.PARAM_DATE, dps.getDate());
                            moDialogAnnulCfdi.setValue(SDialogAnnulCfdi.PARAM_NUMBER, dps.getDpsNumber());
                            moDialogAnnulCfdi.setValue(SDialogAnnulCfdi.PARAM_UUID, dps.getDbmsDataCfd().getUuid());
                            moDialogAnnulCfdi.setValue(SModConsts.TRNS_TP_CFD, SDataConstantsSys.TRNS_TP_CFD_INV);
                            moDialogAnnulCfdi.setVisible(true);

                            if (moDialogAnnulCfdi.getFormResult() == SLibConstants.FORM_RESULT_OK) {
                                annul = true;
                                params.getParamsMap().put(SGuiConsts.PARAM_DATE, moDialogAnnulCfdi.getAnnulDate());
                                // SGuiConsts.PARAM_REQ_DOC is used to indicate if SAT cancellation is required (true/false):
                                params.getParamsMap().put(SGuiConsts.PARAM_REQ_DOC, moDialogAnnulCfdi.getAnnulSat());
                                // cause of annulation:
                                params.getParamsMap().put(SModConsts.TRNU_TP_DPS_ANN, moDialogAnnulCfdi.getDpsAnnulType());
                                
                                params.getParamsMap().put(SGuiConsts.PARAM_ANNUL_REASON, moDialogAnnulCfdi.getAnnulReason());
                                params.getParamsMap().put(SGuiConsts.PARAM_ANNUL_RELATED_UUID, moDialogAnnulCfdi.getAnnulRelatedUuid());
                                params.getParamsMap().put(SGuiConsts.PARAM_ANNUL_RETRY_CANCEL, moDialogAnnulCfdi.isRetryCancelSelected());
                            }
                        }
                        else {
                            annul = true;
                            params.getParamsMap().put(SGuiConsts.PARAM_DATE, miClient.getSession().getCurrentDate());
                            // SGuiConsts.PARAM_REQ_DOC is used to indicate if SAT cancellation is required (false):
                            params.getParamsMap().put(SGuiConsts.PARAM_REQ_DOC, false);
                            // cause of annulation:
                            params.getParamsMap().put(SModConsts.TRNU_TP_DPS_ANN, SModSysConsts.TRNU_TP_DPS_ANN_NA);
                            
                            params.getParamsMap().put(SGuiConsts.PARAM_ANNUL_REASON, "");
                            params.getParamsMap().put(SGuiConsts.PARAM_ANNUL_RELATED_UUID, "");
                            params.getParamsMap().put(SGuiConsts.PARAM_ANNUL_RETRY_CANCEL, false);
                        }
                    }

                    if (annul) {
                        if (miClient.getGuiModule(mnModule).annulRegistry(mnTabType, moTablePane.getSelectedTableRow().getPrimaryKey(), params) == SLibConstants.DB_ACTION_ANNUL_OK) {
                            miClient.getGuiModule(mnModule).refreshCatalogues(mnTabType);
                        }
                    }
                }
            }
        }
    }

    private void actionImport() {
        if (jbImport.isEnabled()) {
            moDialogDpsFinder.formReset();
            moDialogDpsFinder.setValue(SLibConstants.VALUE_FILTER_KEY, getDpsClassPreviousKey());
            moDialogDpsFinder.setVisible(true);

            if (moDialogDpsFinder.getFormResult() == SLibConstants.FORM_RESULT_OK) {
                int[] adjustmentSubtypeKey = (int[]) moDialogDpsFinder.getValue(SDataConstants.TRNS_STP_DPS_ADJ);
                Object complement = null;
                boolean isMatReqImport = false;
                
                if (adjustmentSubtypeKey != null) {
                    // complemento para crear un documento de ajuste:
                    complement = new Object[] {
                        getDpsTypeKey(),
                        false, // parámetro sin uso!!!
                        moDialogDpsFinder.getValue(SDataConstants.TRN_DPS),
                        adjustmentSubtypeKey,
                        moDialogDpsFinder.getValue(SLibConstants.VALUE_CURRENCY_LOCAL), // convertir a moneda local!
                        isMatReqImport // solo se usa si la categoría del documento es "compras"
                    };
                }
                else {
                    // complemento para crear un documento:
                    complement = new Object[] {
                        getDpsTypeKey(),
                        false, // parámetro sin uso!!!
                        moDialogDpsFinder.getValue(SDataConstants.TRN_DPS),
                        null,
                        moDialogDpsFinder.getValue(SLibConstants.VALUE_CURRENCY_LOCAL), // convertir a moneda local!
                        isMatReqImport // solo se usa si la categoría del documento es "compras"
                    };
                }
                
                miClient.getGuiModule(mnModule).setFormComplement(complement);
                if (miClient.getGuiModule(mnModule).showForm(mnTabType, null) == SLibConstants.DB_ACTION_SAVE_OK) {
                    miClient.getGuiModule(mnModule).refreshCatalogues(mnTabType);
                    SDataUtilities.showDpsRecord(miClient, (SDataDps) miClient.getGuiModule(mnModule).getRegistry());
                }
            }
        }
    }

    private void actionCopy() {
        if (jbCopy.isEnabled()) {
            if (isRowSelected()) {
                miClient.getGuiModule(mnModule).setFormComplement(new Object[] { getDpsTypeKey() });  // document type key
                if (miClient.getGuiModule(mnModule).showFormForCopy(mnTabType, moTablePane.getSelectedTableRow().getPrimaryKey()) == SLibConstants.DB_ACTION_SAVE_OK) {
                    miClient.getGuiModule(mnModule).refreshCatalogues(mnTabType);
                    SDataUtilities.showDpsRecord(miClient, (SDataDps) miClient.getGuiModule(mnModule).getRegistry());
                }
            }
        }
    }
    
    private void actionImportCfdi(boolean linkToDps) {
        if (linkToDps ? jbImportCfdiWithDps.isEnabled() : jbImportCfdiWithOutDps.isEnabled()) {
            if (miClient.getSessionXXX().getCurrentCompanyBranchId() == 0) {
                // no branch selected in current user session:
                miClient.showMsgBoxWarning(SLibConstants.MSG_ERR_GUI_SESSION_BRANCH + "\n"
                        + "No se puede importar o capturar " + (mbIsDocInvoices ? "facturas" : "notas de crédito") + ", hasta que se seleccione una sucursal de la empresa.");
            }
            else {
                try {
                    SImportUtils.importCfdiAndCreateAndSaveDps(miClient, getDpsTypeKey(), null, null, linkToDps, null, moDialogDpsFinder, null);
                }
                catch (Exception e) {
                    SLibUtilities.renderException(this, e);
                }
            }
        }
    }
    
    private void actionImportMaterialRequest() {
        SDialogDpsMaterialRequestLink oDialog = new SDialogDpsMaterialRequestLink(miClient, getDpsTypeKey());
        oDialog.setValue(SDataConstants.TRN_DPS, null);
        oDialog.setFormVisible(true);
        if (oDialog.getFormResult() == SLibConstants.FORM_RESULT_OK) {
            Object complement = new Object[] {
                getDpsTypeKey(),
                false, // parámetro sin uso!!!
                oDialog.getValue(SDataConstants.TRN_DPS),
                null,
                true, // XXX (Sergio Flores, 2025-10-01: Validar si este parámetro es correcto, es para forzar la conversión del documento de origen a moneda local
                true
            };
            
            miClient.getGuiModule(mnModule).setFormComplement(complement);
            if (miClient.getGuiModule(mnModule).showForm(mnTabType, null) == SLibConstants.DB_ACTION_SAVE_OK) {
                miClient.getGuiModule(mnModule).refreshCatalogues(mnTabType);
                SDataUtilities.showDpsRecord(miClient, (SDataDps) miClient.getGuiModule(mnModule).getRegistry());
            }
        }
    }
    
    private void actionChangeDpsEntryItem() {
        try {
            if (jbChangeDpsEntryItem.isEnabled()) {
                if (isRowSelected()) {
                    SDbSupplierFileProcess fileProcess = new SDbSupplierFileProcess();
                    fileProcess.read(miClient.getSession(), (int[]) moTablePane.getSelectedTableRow().getPrimaryKey());
                    if (fileProcess.getDps().getFkDpsAuthorizationStatusId() != SDataConstantsSys.TRNS_ST_DPS_AUTHORN_PENDING &&
                            fileProcess.getDps().getFkDpsAuthorizationStatusId() != SDataConstantsSys.TRNS_ST_DPS_AUTHORN_AUTHORN) {
                        if (!fileProcess.getDpsHasLinkedDocs(miClient.getSession())) {
                            if (miClient.getGuiModule(mnModule).showForm(SDataConstants.TRNX_DPS_EDIT, moTablePane.getSelectedTableRow().getPrimaryKey()) == SLibConstants.DB_ACTION_SAVE_OK) {
                                miClient.getGuiModule(mnModule).refreshCatalogues(mnTabType);
                            }
                        }
                        else {
                            miClient.showMsgBoxWarning("No se pueden cambiar los datos de las partidas porque el pedido seleccionado tiene vínculos con facturas.");
                        }
                    }
                    else {
                        miClient.showMsgBoxWarning("No se pueden cambiar los datos de las partidas porque el estatus de autorización del pedido seleccionada es '" + fileProcess.getDpsStatus() + "'.");
                    }
                }
            }
        }
        catch (Exception e) {
            miClient.showMsgBoxWarning(e.getMessage());
        }
    }
    
    private void actionChangeDeliveryAddress() {
        if (jbChangeDeliveryAddress.isEnabled()) {
            if (isRowSelected()) {
                if (moDialogUpdateDpsDeliveryAddress == null) {
                    moDialogUpdateDpsDeliveryAddress = new SDialogUpdateDpsDeliveryAddress(miClient);
                }
                
                moDialogUpdateDpsDeliveryAddress.formReset();
                moDialogUpdateDpsDeliveryAddress.setValue(SDataConstants.TRN_DPS, moTablePane.getSelectedTableRow().getPrimaryKey());
                moDialogUpdateDpsDeliveryAddress.setFormVisible(true);

                if (moDialogUpdateDpsDeliveryAddress.getFormResult() == SLibConstants.FORM_RESULT_OK) {
                    miClient.getGuiModule(mnModule).refreshCatalogues(mnTabType);
                }
            }
        }
    }
            
    private void actionChangeAgentSupervisor() {
        if (jbChangeAgentSupervisor.isEnabled()) {
            if (isRowSelected()) {
                if (moDialogUpdateDpsSalesAgentComms == null) {
                    moDialogUpdateDpsSalesAgentComms = new SDialogUpdateDpsSalesAgentComms(miClient);
                }
                
                moDialogUpdateDpsSalesAgentComms.formReset();
                moDialogUpdateDpsSalesAgentComms.setValue(SDataConstants.TRN_DPS, moTablePane.getSelectedTableRow().getPrimaryKey());
                moDialogUpdateDpsSalesAgentComms.setFormVisible(true);

                if (moDialogUpdateDpsSalesAgentComms.getFormResult() == SLibConstants.FORM_RESULT_OK) {
                    miClient.getGuiModule(mnModule).refreshCatalogues(mnTabType);
                }
            }
        }
    }

    private void actionSetDeliveryDate() {
        if (jbSetDeliveryDate.isEnabled()) {
            if (isRowSelected()) {
                if (moDialogUpdateDpsLogistics == null) {
                    moDialogUpdateDpsLogistics = new SDialogUpdateDpsLogistics(miClient);
                }
                
                moDialogUpdateDpsLogistics.formReset();
                moDialogUpdateDpsLogistics.setValue(SDataConstants.TRN_DPS, moTablePane.getSelectedTableRow().getPrimaryKey());
                moDialogUpdateDpsLogistics.setFormVisible(true);

                if (moDialogUpdateDpsLogistics.getFormResult() == SLibConstants.FORM_RESULT_OK) {
                    miClient.getGuiModule(mnModule).refreshCatalogues(mnTabType);
                }
            }
        }
    }
    
    // Modificar fecha de facturas de ventas:
    
    private void actionChangeDpsDate() {
        if (jbChangeDpsDate.isEnabled()) {
            if (isRowSelected()) {
                SDataDps dps = (SDataDps) SDataUtilities.readRegistry(miClient, SDataConstants.TRN_DPS, moTablePane.getSelectedTableRow().getPrimaryKey(), SLibConstants.EXEC_MODE_SILENT);

                if (dps != null && !SDataUtilities.isPeriodOpen(miClient, dps.getDate())) {
                    miClient.showMsgBoxWarning(SLibConstants.MSG_ERR_GUI_PER_CLOSE);
                    return;
                }
                if (moDialogUpdateDpsDate == null) {
                    moDialogUpdateDpsDate = new SDialogUpdateDpsDate(miClient);
                }
                
                moDialogUpdateDpsDate.formReset();
                moDialogUpdateDpsDate.setValue(SDataConstants.TRN_DPS, moTablePane.getSelectedTableRow().getPrimaryKey());
                
                if (moDialogUpdateDpsDate.getFormResult() == SLibConstants.UNDEFINED) { // chack if date can be changed
                    moDialogUpdateDpsDate.setFormVisible(true);
                    
                    if (moDialogUpdateDpsDate.getFormResult() == SLibConstants.FORM_RESULT_OK) {
                        miClient.getGuiModule(mnModule).refreshCatalogues(mnTabType);
                    }
                }
            }
        }
    }
    
    private void actionSetReferenceCommissions() {
        if (jbSetReferenceCommissions.isEnabled()) {
            if (isRowSelected()) {
                if (moDialogUpdateDpsRefCommissions == null) {
                    moDialogUpdateDpsRefCommissions = new SDialogUpdateDpsReferenceComms(miClient);
                }
                
                moDialogUpdateDpsRefCommissions.formReset();
                moDialogUpdateDpsRefCommissions.setValue(SDataConstants.TRN_DPS, moTablePane.getSelectedTableRow().getPrimaryKey());
                moDialogUpdateDpsRefCommissions.setFormVisible(true);

                if (moDialogUpdateDpsRefCommissions.getFormResult() == SLibConstants.FORM_RESULT_OK) {
                    miClient.getGuiModule(mnModule).refreshCatalogues(mnTabType);
                }
            }
        }
    }

    private void actionViewNotes() {
        if (jbViewNotes.isEnabled()) {
            if (isRowSelected()) {
                SModuleUtilities.showDocumentNotes(miClient, SDataConstants.TRN_DPS, moTablePane.getSelectedTableRow());
            }
        }
    }

    private void actionViewLinks() {
        if (jbViewLinks.isEnabled()) {
            if (isRowSelected()) {
                SModuleUtilities.showDocumentLinks(miClient, moTablePane.getSelectedTableRow());
            }
        }
    }
    
    private void actionViewContractAnalysis() {
        if (jbViewContractAnalysis.isEnabled()) {
            if (isRowSelected()) {
                SDataDps dps = (SDataDps) SDataUtilities.readRegistry(miClient, SDataConstants.TRN_DPS, moTablePane.getSelectedTableRow().getPrimaryKey(), SLibConstants.EXEC_MODE_VERBOSE);
                
                if (moDialogContractAnalysis == null) {
                    moDialogContractAnalysis = new SDialogContractAnalysis(miClient);
                }

                moDialogContractAnalysis.formReset();
                moDialogContractAnalysis.setValue(SDataConstants.TRN_DPS, dps);
                moDialogContractAnalysis.setFormVisible(true);
            }
        }
    }
    
    private void actionRevertLinks() {
        try {
            if (jbRevertLinks.isEnabled()) {
                if (isRowSelected()) {
                    SDataDps dps = (SDataDps) SDataUtilities.readRegistry(miClient, SDataConstants.TRN_DPS, moTablePane.getSelectedTableRow().getPrimaryKey(), SLibConstants.EXEC_MODE_SILENT);
                    dps.setAuxCheckDpsLinks(false);
                    boolean movs = false;
                    String message = "";
                    String sql = "SELECT DISTINCT 6 AS f_id_type, 'SURTIDO ALMACÉN' AS f_type, d.dt, t.code AS f_code, CONCAT(d.num_ser, IF(LENGTH(d.num_ser) = 0, '', '-'), d.num) AS f_num, 0 AS f_tot, 0 AS f_tot_cur, 'N/A' AS f_cur, b.code AS f_cob " +
                            "FROM trn_diog AS d " +
                            "INNER JOIN trn_diog_ety AS de ON d.id_year = de.id_year AND d.id_doc = de.id_doc AND d.b_del = 0 AND de.b_del = 0 " +
                            "INNER JOIN erp.trns_tp_iog AS t ON d.fid_ct_iog = t.id_ct_iog AND d.fid_cl_iog = t.id_cl_iog AND d.fid_tp_iog = t.id_tp_iog " +
                            "INNER JOIN erp.bpsu_bpb AS b ON d.fid_cob = b.id_bpb " +
                            "WHERE de.fid_dps_year_n = " + dps.getPkYearId() + " AND de.fid_dps_doc_n = " + dps.getPkDocId() + " AND de.fid_dps_adj_year_n IS NULL AND de.fid_dps_adj_doc_n IS NULL ;";
                    try (ResultSet resultSet = miClient.getSession().getStatement().executeQuery(sql)) {
                        while (resultSet.next()) {
                            movs = true;
                            message += "Fecha doc.: " + SLibUtils.DateFormatDate.format(resultSet.getDate("dt")) + ", Folio doc.: " + resultSet.getString("f_num") + ", Código: " + resultSet.getString("f_code") + "\n";
                        }
                    }
                    if (movs) {
                        boolean ords = false;
                        sql = "SELECT DISTINCT d.* " +
                                "FROM trn_dps_dps_supply AS s " +
                                "INNER JOIN trn_dps AS d ON s.id_src_year = d.id_year AND s.id_src_doc = d.id_doc AND d.b_del = 0 " +
                                "WHERE s.id_des_year = " + dps.getPkYearId() + " " +
                                "AND s.id_des_doc = " + dps.getPkDocId() + " AND fid_cl_dps = " + SDataConstantsSys.TRNS_CL_DPS_ORD + ";";
                        try (ResultSet resultSet = miClient.getSession().getStatement().executeQuery(sql)) {
                            if (resultSet.next()) {
                                ords = true;
                            }
                        }
                        if (!ords) {
                            if (movs) {
                                miClient.showMsgBoxInformation("El documento no tiene pedidos, elimine los siguientes docs. de inventarios de manera manual: \n" + message);
                            }
                        }
                        else {
                            boolean noMovLink = false;
                            message = "";
                            //Muestra todos los movimientos de compra, el left hace la exclucion de los que no se pueden relacionar
                            sql = "SELECT DISTINCT d.dt, t.code AS f_code, CONCAT(d.num_ser, IF(LENGTH(d.num_ser) = 0, '', '-'), d.num) AS f_num, d.id_year, d.id_doc, a.year_ord, a.doc_ord " +
                                    "FROM trn_diog AS d " +
                                    "INNER JOIN trn_diog_ety AS de ON d.id_year = de.id_year AND d.id_doc = de.id_doc AND d.b_del = 0 AND de.b_del = 0 " +
                                    "INNER JOIN erp.trns_tp_iog AS t ON d.fid_ct_iog = t.id_ct_iog AND d.fid_cl_iog = t.id_cl_iog AND d.fid_tp_iog = t.id_tp_iog " +
                                    "INNER JOIN erp.bpsu_bpb AS b ON d.fid_cob = b.id_bpb " +
                                    "LEFT JOIN " +
                                    "( SELECT de.id_year year_ord, de.id_doc doc_ord, de.id_ety ety_ord, de.orig_qty qty_ord, de.fid_item, de.fid_unit, s.id_des_ety ety_fac, die.id_year year_diog, die.id_doc doc_diog, die.id_ety ety_diog, die.orig_qty qty_diog, " +
                                    "de.orig_qty - COALESCE((SELECT SUM(orig_qty) " +
                                    "FROM trn_diog AS d " +
                                    "INNER JOIN trn_diog_ety AS de ON d.id_year = de.id_year AND d.id_doc = de.id_doc AND d.b_del = 0 AND de.b_del = 0 " +
                                    "INNER JOIN erp.trns_tp_iog AS t ON d.fid_ct_iog = t.id_ct_iog AND d.fid_cl_iog = t.id_cl_iog AND d.fid_tp_iog = t.id_tp_iog " +
                                    "INNER JOIN erp.bpsu_bpb AS b ON d.fid_cob = b.id_bpb " +
                                    "WHERE de.fid_dps_year_n = de.id_year AND de.fid_dps_doc_n = de.id_doc AND de.fid_dps_ety_n = de.id_ety AND de.fid_dps_adj_year_n IS NULL AND de.fid_dps_adj_doc_n IS NULL) , 0) surt_ord " +
                                    "FROM trn_dps_dps_supply AS s " +
                                    "INNER JOIN trn_dps AS d ON s.id_src_year = d.id_year AND s.id_src_doc = d.id_doc AND d.b_del = 0 " +
                                    "INNER JOIN trn_dps_ety AS de ON d.id_year = de.id_year AND d.id_doc = de.id_doc AND de.b_del = 0 " +
                                    "INNER JOIN erp.trnu_tp_dps AS t ON d.fid_ct_dps = t.id_ct_dps AND d.fid_cl_dps = t.id_cl_dps AND d.fid_tp_dps = t.id_tp_dps " +
                                    "INNER JOIN trn_diog_ety AS die ON s.id_des_year = die.fid_dps_year_n AND s.id_des_doc = die.fid_dps_doc_n AND s.id_des_ety = die.fid_dps_ety_n AND die.fid_item = de.fid_item and die.fid_unit= de.fid_unit AND NOT die.b_del " +
                                    "INNER JOIN trn_diog AS di ON die.id_year = di.id_year AND die.id_doc = di.id_doc AND NOT di.b_del " +
                                    "WHERE s.id_des_year = " + dps.getPkYearId() + " AND s.id_des_doc = " + dps.getPkDocId() + " " +
                                    //"#Cantidad pendiente de surir de la OC, si la cantidad pendiente es mayor o igual al movimiento, si se puede relacionar " +
                                    "AND (de.orig_qty - COALESCE((SELECT SUM(orig_qty) " +
                                    "FROM trn_diog AS d " +
                                    "INNER JOIN trn_diog_ety AS de ON d.id_year = de.id_year AND d.id_doc = de.id_doc AND d.b_del = 0 AND de.b_del = 0 " +
                                    "INNER JOIN erp.trns_tp_iog AS t ON d.fid_ct_iog = t.id_ct_iog AND d.fid_cl_iog = t.id_cl_iog AND d.fid_tp_iog = t.id_tp_iog " +
                                    "INNER JOIN erp.bpsu_bpb AS b ON d.fid_cob = b.id_bpb " +
                                    "WHERE de.fid_dps_year_n = de.id_year AND de.fid_dps_doc_n = de.id_doc AND de.fid_dps_ety_n = de.id_ety AND de.fid_dps_adj_year_n IS NULL AND de.fid_dps_adj_doc_n IS NULL) , 0)) >= die.orig_qty ) " +
                                    "AS a ON a.year_diog = d.id_year AND a.doc_diog = d.id_doc " +
                                    "WHERE de.fid_dps_year_n = " + dps.getPkYearId() + " AND de.fid_dps_doc_n = " + dps.getPkDocId() + " AND de.fid_dps_adj_year_n IS NULL AND de.fid_dps_adj_doc_n IS NULL AND year_ord IS NULL;";
                            try (ResultSet resultSet = miClient.getSession().getStatement().executeQuery(sql)) {
                                while (resultSet.next()) {
                                    noMovLink = true;
                                    message += "Fecha doc.: " + SLibUtils.DateFormatDate.format(resultSet.getDate("dt")) + ", Folio doc.: " + resultSet.getString("f_num") + ", Código: " + resultSet.getString("f_code") + "\n";
                                }
                            }
                            if (noMovLink) {
                                miClient.showMsgBoxInformation("No se pueden mover los vínculos a pedidos debido que hay vínculos no relacionados a un pedido.\nElimine los siguientes docs. de inventarios de forma manual\n" + message);
                            }
                            else if (dps.canDelete(miClient.getSession().getDatabase().getConnection()) != SLibConstants.DB_CAN_DELETE_YES) {
                                miClient.showMsgBoxWarning(dps.getDbmsError());
                            }
                            else {
                                // cambiar la referencia de los diog
                                if (miClient.showMsgBoxConfirm("¿Está seguro de mover los vínculos de movimientos de almacén del documento a sus pedidos?\nEsta acción no se puede revertir.") == JOptionPane.OK_OPTION) {
                                    int cont = 0;
                                    Statement statement = miClient.getSession().getDatabase().getConnection().createStatement();
                                    sql = "SELECT de.id_year year_ord, de.id_doc doc_ord, de.id_ety ety_ord, de.orig_qty qty_ord, de.fid_item, de.fid_unit, s.id_des_ety ety_fac, die.id_year year_diog, die.id_doc doc_diog, die.id_ety ety_diog, die.orig_qty qty_diog, " +
                                            "de.orig_qty - COALESCE((SELECT SUM(orig_qty) " +
                                            "FROM trn_diog AS d " +
                                            "INNER JOIN trn_diog_ety AS de ON d.id_year = de.id_year AND d.id_doc = de.id_doc AND d.b_del = 0 AND de.b_del = 0 " +
                                            "INNER JOIN erp.trns_tp_iog AS t ON d.fid_ct_iog = t.id_ct_iog AND d.fid_cl_iog = t.id_cl_iog AND d.fid_tp_iog = t.id_tp_iog " +
                                            "INNER JOIN erp.bpsu_bpb AS b ON d.fid_cob = b.id_bpb " +
                                            "WHERE de.fid_dps_year_n = de.id_year AND de.fid_dps_doc_n = de.id_doc AND de.fid_dps_ety_n = de.id_ety AND de.fid_dps_adj_year_n IS NULL AND de.fid_dps_adj_doc_n IS NULL) , 0) surt_ord " +
                                            "FROM trn_dps_dps_supply AS s " +
                                            "INNER JOIN trn_dps AS d ON s.id_src_year = d.id_year AND s.id_src_doc = d.id_doc AND d.b_del = 0 " +
                                            "INNER JOIN trn_dps_ety AS de ON d.id_year = de.id_year AND d.id_doc = de.id_doc AND de.b_del = 0 " +
                                            "INNER JOIN erp.trnu_tp_dps AS t ON d.fid_ct_dps = t.id_ct_dps AND d.fid_cl_dps = t.id_cl_dps AND d.fid_tp_dps = t.id_tp_dps " +
                                            "INNER JOIN trn_diog_ety AS die ON s.id_des_year = die.fid_dps_year_n AND s.id_des_doc = die.fid_dps_doc_n AND s.id_des_ety = die.fid_dps_ety_n AND die.fid_item = de.fid_item and die.fid_unit= de.fid_unit AND NOT die.b_del " +
                                            "INNER JOIN trn_diog AS di ON die.id_year = di.id_year AND die.id_doc = di.id_doc AND NOT di.b_del " +
                                            "WHERE s.id_des_year = " + dps.getPkYearId() + " AND s.id_des_doc = " + dps.getPkDocId() + " " +
                                            //"#Cantidad pendiente de surir de la OC, si la cantidad pendiente es mayor o igual al movimiento, si se puede relacionar " +
                                            "AND (de.orig_qty - COALESCE((SELECT SUM(orig_qty) " +
                                            "FROM trn_diog AS d " +
                                            "INNER JOIN trn_diog_ety AS de ON d.id_year = de.id_year AND d.id_doc = de.id_doc AND d.b_del = 0 AND de.b_del = 0 " +
                                            "INNER JOIN erp.trns_tp_iog AS t ON d.fid_ct_iog = t.id_ct_iog AND d.fid_cl_iog = t.id_cl_iog AND d.fid_tp_iog = t.id_tp_iog " +
                                            "INNER JOIN erp.bpsu_bpb AS b ON d.fid_cob = b.id_bpb " +
                                            "WHERE de.fid_dps_year_n = de.id_year AND de.fid_dps_doc_n = de.id_doc AND de.fid_dps_ety_n = de.id_ety AND de.fid_dps_adj_year_n IS NULL AND de.fid_dps_adj_doc_n IS NULL) , 0)) >= die.orig_qty;";
                                    try (ResultSet resultSet = miClient.getSession().getStatement().executeQuery(sql)) {
                                        while (resultSet.next()) {
                                            cont++;
                                            sql = "UPDATE trn_diog_ety SET fid_dps_year_n = " + resultSet.getInt("year_ord") + ", fid_dps_doc_n = " + resultSet.getInt("doc_ord") + ", fid_dps_ety_n = " + resultSet.getInt("ety_ord") + " " +
                                                    "WHERE id_year = " + resultSet.getInt("year_diog") + " AND id_doc = " + resultSet.getInt("doc_diog") + " AND id_ety = " + resultSet.getInt("ety_diog");
                                            statement.execute(sql);

                                            sql = "UPDATE trn_diog SET fid_dps_year_n = " + resultSet.getInt("year_ord") + ", fid_dps_doc_n = " + resultSet.getInt("doc_ord") + " " +
                                                    "WHERE id_year = " + resultSet.getInt("year_diog") + " AND id_doc = " + resultSet.getInt("doc_diog") + " ";
                                            statement.execute(sql);
                                            
                                            sql = "UPDATE trn_stk SET fid_dps_year_n = " + resultSet.getInt("year_ord") + ", fid_dps_doc_n = " + resultSet.getInt("doc_ord") + ", fid_dps_ety_n = " + resultSet.getInt("ety_ord") + " " +
                                                    "WHERE fid_dps_year_n = " + dps.getPkYearId() + " AND fid_dps_doc_n = " + dps.getPkDocId() + " AND fid_dps_ety_n = " + resultSet.getInt("ety_fac") + " ";
                                            statement.execute(sql);

                                            sql = "DELETE FROM trn_dps_dps_supply WHERE id_des_year = " + dps.getPkYearId() + " AND id_des_doc = " + dps.getPkDocId();
                                            statement.execute(sql);
                                            
                                            SDataDpsEntryIogEntryTransfer tr = new SDataDpsEntryIogEntryTransfer();
                                            tr.setPkDpsSourceYearId(dps.getPkYearId());
                                            tr.setPkDpsSourceDocId(dps.getPkDocId());
                                            tr.setPkDpsSourceEntryId(resultSet.getInt("ety_fac"));
                                            tr.setPkDpsDestinyYearId(resultSet.getInt("year_ord"));
                                            tr.setPkDpsDestinyDocId(resultSet.getInt("doc_ord"));
                                            tr.setPkDpsDestinyEntryId(resultSet.getInt("ety_ord"));
                                            tr.setPkDiogYearId(resultSet.getInt("year_diog"));
                                            tr.setPkDiogDocId(resultSet.getInt("doc_diog"));
                                            tr.setPkDiogEntryId(resultSet.getInt("ety_diog"));
                                            tr.save(statement.getConnection());
                                        }
                                    }

                                    miClient.showMsgBoxInformation("Se movieron " + cont + " vínculos de movimientos de almacén a los pedidos correspondientes.");
                                }
                            }
                        }
                    }
                    else {
                        miClient.showMsgBoxInformation("El documento no tiene vínculos con movimientos de almacén.");                                
                    }                    
                }
            }
        }
        catch (Exception e) {
            miClient.showMsgBoxWarning(e.getMessage());
        }
    }

    private void actionViewAccountingRecord() {
        if (jbViewAccountingRecord.isEnabled()) {
            if (isRowSelected()) {
                SDataDps dps = (SDataDps) SDataUtilities.readRegistry(miClient, SDataConstants.TRN_DPS, moTablePane.getSelectedTableRow().getPrimaryKey(), SLibConstants.EXEC_MODE_SILENT);
                
                if (dps.getDbmsRecordKey() == null) {
                    miClient.showMsgBoxInformation("El documento no tiene póliza contable.");
                }
                else {
                    miClient.getGuiModule(SDataConstants.MOD_FIN).showForm(SDataConstants.FINX_REC_RO, dps.getDbmsRecordKey());
                }
            }
        }
    }

    private void actionViewAccountingDetailsDps() {
        if (jbViewAccountingDetailsDps.isEnabled()) {
            if (isRowSelected()) {
                SDataDps dps = (SDataDps) SDataUtilities.readRegistry(miClient, SDataConstants.TRN_DPS, moTablePane.getSelectedTableRow().getPrimaryKey(), SLibConstants.EXEC_MODE_SILENT);
                SDataBizPartner bizPartner = (SDataBizPartner) SDataUtilities.readRegistry(miClient, SDataConstants.BPSU_BP, new int[] { dps.getFkBizPartnerId_r() }, SLibConstants.EXEC_MODE_SILENT);
                
                if (moDialogAccountingMoveDpsBizPartner == null) {
                    moDialogAccountingMoveDpsBizPartner = new SDialogAccountingMoveDpsBizPartner(miClient, mnTabTypeAux01);
                }

                moDialogAccountingMoveDpsBizPartner.refreshAccountingDetail();
                moDialogAccountingMoveDpsBizPartner.setParamBizPartnerName(bizPartner.getBizPartner());
                moDialogAccountingMoveDpsBizPartner.setParamDpsNumber(dps.getNumberSeries() + (dps.getNumberSeries().length() == 0 ? "" : "-") + dps.getNumber());
                moDialogAccountingMoveDpsBizPartner.setParamDpsKey(moTablePane.getSelectedTableRow().getPrimaryKey());
                moDialogAccountingMoveDpsBizPartner.setParamBizPartnerKey(null);
                moDialogAccountingMoveDpsBizPartner.showAccountingDetail(miClient.getSessionXXX().getWorkingYear(), miClient.getSessionXXX().getWorkingDate());
            }
        }
    }

    private void actionViewAccountingDetailsBizPartner() {
        if (jbViewAccountingDetailsDps.isEnabled()) {
            if (isRowSelected()) {
                SDataDps dps = (SDataDps) SDataUtilities.readRegistry(miClient, SDataConstants.TRN_DPS, moTablePane.getSelectedTableRow().getPrimaryKey(), SLibConstants.EXEC_MODE_SILENT);
                SDataBizPartner bizPartner = (SDataBizPartner) SDataUtilities.readRegistry(miClient, SDataConstants.BPSU_BP, new int[] { dps.getFkBizPartnerId_r() }, SLibConstants.EXEC_MODE_SILENT);
                
                if (moDialogAccountingMoveDpsBizPartner == null) {
                    moDialogAccountingMoveDpsBizPartner = new SDialogAccountingMoveDpsBizPartner(miClient, mnTabTypeAux01);
                }

                moDialogAccountingMoveDpsBizPartner.refreshAccountingDetail();
                moDialogAccountingMoveDpsBizPartner.setParamBizPartnerName(bizPartner.getBizPartner());
                moDialogAccountingMoveDpsBizPartner.setParamDpsNumber("");
                moDialogAccountingMoveDpsBizPartner.setParamDpsKey(null);
                moDialogAccountingMoveDpsBizPartner.setParamBizPartnerKey(new int[] { dps.getFkBizPartnerId_r() });
                moDialogAccountingMoveDpsBizPartner.showAccountingDetail(miClient.getSessionXXX().getWorkingYear(), miClient.getSessionXXX().getWorkingDate());
            }
        }
    }

    private void actionPrintByRange() throws Exception {
        new SDialogPrintCfdiMasive(miClient, getDpsTypeKey()).setVisible(true);
    }
    
    private File getRouteImgReport() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setCurrentDirectory(new java.io.File("C:\\"));
        fileChooser.setDialogTitle("Seleccionar imagen");
        fileChooser.setFileSelectionMode(JFileChooser.FILES_AND_DIRECTORIES);
        FileNameExtensionFilter filter = SFileUtilities.createFileNameExtensionFilter(SFileUtilities.IMGS_jpg_png);
        fileChooser.setFileFilter(filter);
        fileChooser.setAcceptAllFileFilterUsed(false);

        if (fileChooser.showDialog(null, "Subir") == JFileChooser.APPROVE_OPTION) {
            System.out.println("getSelectedFile() : " + fileChooser.getSelectedFile());
        }
        
        return fileChooser.getSelectedFile();
    }
    
    private String getUsQuantityFormat() throws Exception {
        String format = "";
        String jsonUsConfig = SCfgUtils.getParamValue(miClient.getSession().getStatement(), SDataConstantsSys.CFG_PARAM_TRN_DPS_US);
        
        if (!jsonUsConfig.isEmpty()) {
            JSONParser jsonParser = new JSONParser();
            JSONObject jsonObject = (JSONObject) jsonParser.parse(jsonUsConfig);
            format = jsonObject.get("qtyFormat").toString();
        }
        
        return format;
    }
    
    private void actionPrint(final boolean contractKgAsTon) {
        if ((!contractKgAsTon && jbPrint.isEnabled()) || (contractKgAsTon && jbPrintContractKgAsTon.isEnabled())) {
            if (isRowSelected()) {
                SDataDps dps = (SDataDps) SDataUtilities.readRegistry(miClient, SDataConstants.TRN_DPS, moTablePane.getSelectedTableRow().getPrimaryKey(), SLibConstants.EXEC_MODE_SILENT);

                if (dps.getDbmsDataCfd() != null) {
                    try {
                        SCfdUtils.printCfd(miClient, dps.getDbmsDataCfd(), SLibConstants.UNDEFINED, SDataConstantsPrint.PRINT_MODE_VIEWER, 1, false);
                    }
                    catch (Exception e) {
                        SLibUtilities.renderException(this, e);
                    }
                }
                else {
                    SDataBizPartner company = miClient.getSessionXXX().getCompany().getDbmsDataCompany();
                    SDataBizPartnerBranch comBranch = (SDataBizPartnerBranch) SDataUtilities.readRegistry(miClient, SDataConstants.BPSU_BPB, new int[] { dps.getFkCompanyBranchId() }, SLibConstants.EXEC_MODE_SILENT);
                    SDataBizPartnerBranch bprBranch = (SDataBizPartnerBranch) SDataUtilities.readRegistry(miClient, SDataConstants.BPSU_BPB, new int[] { dps.getFkBizPartnerBranchId() }, SLibConstants.EXEC_MODE_SILENT);
                    SDataBizPartnerBranchAddress bprBranchAddress = (SDataBizPartnerBranchAddress) SDataUtilities.readRegistry(miClient, SDataConstants.BPSU_BPB_ADD, new int [] { dps.getFkBizPartnerBranchId(), dps.getFkBizPartnerBranchAddressId() }, SLibConstants.EXEC_MODE_SILENT);
                    SDataBizPartnerBranchContact comBranchContact = null;
                    SDataBizPartnerBranchContact bprBranchContact = null;
                    SDataCurrency currency = (SDataCurrency) SDataUtilities.readRegistry(miClient, SDataConstants.CFGU_CUR, new int[] { dps.getFkCurrencyId() }, SLibConstants.EXEC_MODE_SILENT);

                    int comAddressFormat = 0; // standard or US style
                    int bprAddressFormat = 0; // standard or US style
                    boolean includeCountry = false;
                    
                    if (comBranch.getFkAddressFormatTypeId_n() != SLibConstants.UNDEFINED) {
                        comAddressFormat = comBranch.getFkAddressFormatTypeId_n();
                    }
                    else {
                        comAddressFormat = miClient.getSessionXXX().getParamsCompany().getFkDefaultAddressFormatTypeId_n();
                    }
                    
                    if (bprBranch.getFkAddressFormatTypeId_n() != SLibConstants.UNDEFINED) {
                        bprAddressFormat = bprBranch.getFkAddressFormatTypeId_n();
                    }
                    else {
                        bprAddressFormat = miClient.getSessionXXX().getParamsCompany().getFkDefaultAddressFormatTypeId_n();
                    }
                    
                    if (bprBranchAddress.getFkCountryId_n() == comBranch.getDbmsBizPartnerBranchAddressOfficial().getFkCountryId_n()) {
                        includeCountry = false;
                    }
                    else {
                        includeCountry = true;
                    }

                    String[] comAddressTexts = comBranch.getDbmsBizPartnerBranchAddressOfficial().obtainAddress(comAddressFormat, SDataBizPartnerBranchAddress.ADDRESS_4ROWS, includeCountry);
                    String[] bprAddressTexts = bprBranch.getDbmsBizPartnerBranchAddressOfficial().obtainAddress(bprAddressFormat, SDataBizPartnerBranchAddress.ADDRESS_4ROWS, includeCountry);
                    String[] dvyAddressTexts = bprBranchAddress.obtainAddress(bprAddressFormat, SDataBizPartnerBranchAddress.ADDRESS_4ROWS, includeCountry);

                    Map<String, Object> map = null;
                    JasperPrint jasperPrint = null;
                    JasperViewer jasperViewer = null;
                    
                    if (SLibUtilities.belongsTo(dps.getDpsTypeKey(), new int[][] { SDataConstantsSys.TRNU_TP_DPS_SAL_ORD, SDataConstantsSys.TRNU_TP_DPS_PUR_ORD })) {
                        // order:
                        
                        boolean print = true;

                        if (SLibUtilities.compareKeys(dps.getDpsTypeKey(), SDataConstantsSys.TRNU_TP_DPS_PUR_ORD) && !dps.getIsAuthorized()) {
                            print = miClient.showMsgBoxConfirm("El pedido '" + dps.getDpsNumber() + "' no está autorizado. Su estatus es '" + dps.getDbmsAuthorizationStatusName() + "'.\n"
                                    + "De cualquier manera, ¿desea imprimirlo?") == JOptionPane.YES_OPTION;
                        }
                        
                        if (print) {
                            try {
                                setCursor(new Cursor(Cursor.WAIT_CURSOR));
                                
                                String sDbName = null;
                                STrnUtilities.createReportOrder(miClient, null, dps, SDataConstantsPrint.PRINT_MODE_VIEWER, sDbName);
                            }
                            catch (Exception e) {
                                SLibUtilities.renderException(this, e);
                            }
                            finally {
                                setCursor(Cursor.getDefaultCursor());
                            }
                        }
                    }
                    else if (SLibUtilities.compareKeys(dps.getDpsTypeKey(), SDataConstantsSys.TRNU_TP_DPS_SAL_INV)) {
                        // sales invoice:

                        try {
                            setCursor(new Cursor(Cursor.WAIT_CURSOR));
                            
                            if (company.getFiscalId().equals(DCfdConsts.RFC_GEN_INT)) {
                                // international company:
                                
                                comAddressTexts = comBranch.getDbmsBizPartnerBranchAddressOfficial().obtainAddress(comAddressFormat, SDataBizPartnerBranchAddress.ADDRESS_2ROWS, includeCountry);
                                bprAddressTexts = bprBranch.getDbmsBizPartnerBranchAddressOfficial().obtainAddress(bprAddressFormat, SDataBizPartnerBranchAddress.ADDRESS_2ROWS, includeCountry);
                                dvyAddressTexts = bprBranchAddress.obtainAddress(bprAddressFormat, SDataBizPartnerBranchAddress.ADDRESS_2ROWS, includeCountry);
                                
                                SDataBizPartnerBranchContact bprBranchContactForPhone = company.getDbmsBizPartnerBranchHq().getDbmsBizPartnerBranchContacts().get(0);
                                bprBranchContact = bprBranch.getDbmsBizPartnerBranchContacts().size() <= 1 ? null : bprBranch.getDbmsBizPartnerBranchContacts().get(1);

                                map = miClient.createReportParams();
                                map.put("nDpsYearId", dps.getPkYearId());
                                map.put("nDpsDocId", (long) dps.getPkDocId());
                                map.put("sDpsNumber", dps.getDpsNumber());
                                map.put("tDpsDate", dps.getDate());
                                map.put("nDpsDueDays", dps.getDaysOfCredit());
                                
                                switch (company.getFiscalFrgId()) {
                                    case "32089791613":
                                        // Tron USA, Inc.:
                                        map.put("sDpsNote1", "");
                                        map.put("sDpsNote2", "<p><b>PLEASE WIRE TRANSFER TO THE FOLLOWING BANK ACCOUNT NUMBER:</b></p>"
                                                + "<p>BANK OF AMERICA</p>"
                                                + "<p>ACCOUNT NAME: TRON USA INC</p>"
                                                + "<p>ACCOUNT NUMBER: 4881 2043 2992</p>"
                                                + "<p>ROUTING NUMBER: 113000023 / 111000025</p>"
                                                + "<p>WIRE: 026009593</p>"
                                                /* Set additional info if required:
                                                + "<br>"
                                                + "<p>PLEASE SEND CHECKS TO 1546 CHIA WAY LOS ANGELES CA 90041 USA</p>"
                                                + "<p>If you have any questions about this invoice, please contact: jacinta@simplefoods.mx</p>"
                                                */
                                        );
                                        break;
                                        
                                    default:
                                        // Saporis International, Inc.:
                                        map.put("sDpsNote1", "If any fees are not received by Saporis International by the due date, those fees may accrue late interest at a rate of 1.5% of the outstanding balance per month or the maximum rate permitted by the law, whichever is lower.");
                                        map.put("sDpsNote2", "<p><b>PLEASE WIRE TRANSFER TO THE FOLLOWING BANK ACCOUNT NUMBER:</b></p>"
                                                + "<p>BANK OF AMERICA</p>"
                                                + "<p>ACCOUNT NAME: SAPORIS INTERNATIONAL INC</p>"
                                                + "<p>ACCOUNT NUMBER: 325143301493</p>"
                                                + "<p>ROUTING NUMBER: 121000358</p>"
                                                + "<p>WIRE: 026009593</p>"
                                                + "<br>"
                                                + "<p>PLEASE SEND CHECKS TO CALIFORNIA ADRESS 251 SOUTH LAKE AVENUE SUITE 800 PASADENA, CA 91101 USA</p>"
                                                + "<p>If you have any questions about this invoice, please contact: jacinta@simplefoods.mx</p>"
                                        );
                                }
                                
                                map.put("sPONumber", dps.getNumberReference());
                                map.put("sONumber", "");
                                
                                map.put("sIssName", company.getBizPartner());
                                map.put("sIssAddress1", comAddressTexts[0]);
                                map.put("sIssAddress2", comAddressTexts[1]);
                                
                                SDataBizPartner customer = (SDataBizPartner) SDataUtilities.readRegistry(miClient, SDataConstants.BPSU_BP, new int[] { dps.getFkBizPartnerId_r() }, SLibConstants.EXEC_MODE_SILENT);
                                map.put("sCusNumber", customer.getDbmsCategorySettingsCus().getKey());
                                map.put("sCusName", customer.getBizPartner());
                                map.put("sCusAddress1", bprAddressTexts[0]);
                                map.put("sCusAddress2", bprAddressTexts[1]);
                                
                                map.put("sDvyName", customer.getBizPartner());
                                map.put("sDvyAddress1", dvyAddressTexts[0]);
                                map.put("sDvyAddress2", dvyAddressTexts[1]);
                                
                                map.put("sDvyPhone", bprBranchContactForPhone.getAuxTelephoneNumbers());
                                map.put("sDvyContact", bprBranchContact == null ? "" : bprBranchContact.getContact());
                                
                                map.put("sCurCode", miClient.getSession().getSessionCustom().getCurrencyCode(new int[] { dps.getFkCurrencyId() }));
                                
                                map.put("sValueText", SLibUtilities.translateValueToText(dps.getTotalCy_r(), 2,
                                    dps.getFkCurrencyId() == miClient.getSessionXXX().getParamsErp().getDbmsDataCurrency().getPkCurrencyId() ? SLibConstants.LAN_SPANISH :
                                    SLibConstants.LAN_ENGLISH, currency.getTextSingular(), currency.getTextPlural(), currency.getTextPrefix(), currency.getTextSuffix()));
                                
                                if (moUsQuantityFormat == null) {
                                    String format = getUsQuantityFormat();
                                    moUsQuantityFormat = !format.isEmpty() ? new DecimalFormat(format): STrnUtilities.DefaultQuantityFormat;
                                }
                                
                                map.put("oQuantityFormat", moUsQuantityFormat);

                                jasperPrint = SDataUtilities.fillReport(miClient, SDataConstantsSys.REP_TRN_DPS_US, map);
                                jasperViewer = new JasperViewer(jasperPrint, false);
                                jasperViewer.setTitle("Invoice printing");
                                jasperViewer.setVisible(true);
                            }
                            else {
                                // national company:
                                
                                comBranchContact = company.getDbmsBizPartnerBranchHq().getDbmsBizPartnerBranchContacts().size() <= 1 ? null :
                                        company.getDbmsBizPartnerBranchHq().getDbmsBizPartnerBranchContacts().get(1);

                                map = miClient.createReportParams();
                                map.put("nIdYear", dps.getPkYearId());
                                map.put("nIdDoc", dps.getPkDocId());
                                map.put("sAddressLine1", bprAddressTexts[0]);
                                map.put("sAddressLine2", bprAddressTexts[1]);
                                map.put("sAddressLine3", bprAddressTexts[2]);
                                map.put("sAddressLine4", bprAddressTexts.length > 3 ? bprAddressTexts[3] : "");
                                map.put("sAddressDelivery1", dvyAddressTexts[0].compareTo(bprAddressTexts[0]) == 0 ? "": dvyAddressTexts[0]);
                                map.put("sAddressDelivery2", dvyAddressTexts[1].compareTo(bprAddressTexts[1]) == 0 ? "DOMICILIO DEL CLIENTE": dvyAddressTexts[1]);
                                map.put("sAddressDelivery3", dvyAddressTexts[2].compareTo(bprAddressTexts[2]) == 0 ? "": dvyAddressTexts[2]);
                                map.put("sAddressDelivery4", dvyAddressTexts.length > 3 && bprAddressTexts.length > 3 ?
                                    dvyAddressTexts[3].compareTo(bprAddressTexts[3]) == 0 ? "" : dvyAddressTexts[3] : "");
                                map.put("nBizPartnerCategory", SDataConstantsSys.BPSS_CT_BP_CUS);
                                map.put("sValueText", SLibUtilities.translateValueToText(dps.getTotalCy_r(), 2,
                                    dps.getFkCurrencyId() == miClient.getSessionXXX().getParamsErp().getDbmsDataCurrency().getPkCurrencyId() ? SLibConstants.LAN_SPANISH :
                                    SLibConstants.LAN_ENGLISH, currency.getTextSingular(), currency.getTextPlural(), currency.getTextPrefix(), currency.getTextSuffix()));
                                map.put("sErpCurrencyKey", miClient.getSessionXXX().getParamsErp().getDbmsDataCurrency().getKey());
                                map.put("bShowBackground", false);
                                map.put("sManagerFinance", comBranchContact == null ? "" : SLibUtilities.textTrim(comBranchContact.getContactPrefix() + " " + comBranchContact.getFirstname() + " " + comBranchContact.getLastname()));

                                jasperPrint = SDataUtilities.fillReport(miClient, SDataConstantsSys.REP_TRN_DPS, map);
                                jasperViewer = new JasperViewer(jasperPrint, false);
                                jasperViewer.setTitle("Impresión de factura");
                                jasperViewer.setVisible(true);
                            }
                        }
                        catch (Exception e) {
                            SLibUtilities.renderException(this, e);
                        }
                        finally {
                            setCursor(Cursor.getDefaultCursor());
                        }
                    }
                    else if (SLibUtilities.compareKeys(dps.getDpsTypeKey(), SDataConstantsSys.TRNU_TP_DPS_SAL_CN)) {
                        // sales credit note:

                        try {
                            setCursor(new Cursor(Cursor.WAIT_CURSOR));
                            
                            comBranchContact = company.getDbmsBizPartnerBranchHq().getDbmsBizPartnerBranchContacts().size() <= 1 ? null :
                                    company.getDbmsBizPartnerBranchHq().getDbmsBizPartnerBranchContacts().get(1);

                            map = miClient.createReportParams();
                            map.put("nIdYear", dps.getPkYearId());
                            map.put("nIdDoc", dps.getPkDocId());
                            map.put("sAddressLine1", bprAddressTexts[0]);
                            map.put("sAddressLine2", bprAddressTexts[1]);
                            map.put("sAddressLine3", bprAddressTexts[2]);
                            map.put("sAddressLine4", bprAddressTexts.length > 3 ? bprAddressTexts[3] : "");
                            map.put("nBizPartnerCategory", SDataConstantsSys.BPSS_CT_BP_CUS);
                            map.put("sValueText", SLibUtilities.translateValueToText(dps.getTotalCy_r(), 2,
                                dps.getFkCurrencyId() == miClient.getSessionXXX().getParamsErp().getDbmsDataCurrency().getPkCurrencyId() ? SLibConstants.LAN_SPANISH :
                                SLibConstants.LAN_ENGLISH, currency.getTextSingular(), currency.getTextPlural(), currency.getTextPrefix(), currency.getTextSuffix()));
                            map.put("sErpCurrencyKey", miClient.getSessionXXX().getParamsErp().getDbmsDataCurrency().getKey());
                            map.put("bShowBackground", false);
                            map.put("sManagerFinance", comBranchContact == null ? "" : SLibUtilities.textTrim(comBranchContact.getContactPrefix() + " " + comBranchContact.getFirstname() + " " + comBranchContact.getLastname()));

                            jasperPrint = SDataUtilities.fillReport(miClient, SDataConstantsSys.REP_TRN_DPS_ADJ, map);
                            jasperViewer = new JasperViewer(jasperPrint, false);
                            jasperViewer.setTitle("Impresión de nota de crédito");
                            jasperViewer.setVisible(true);
                        }
                        catch (Exception e) {
                            SLibUtilities.renderException(this, e);
                        }
                        finally {
                            setCursor(Cursor.getDefaultCursor());
                        }
                    }
                    else if (SLibUtilities.belongsTo(dps.getDpsTypeKey(), new int[][] { SDataConstantsSys.TRNU_TP_DPS_SAL_CON, SDataConstantsSys.TRNU_TP_DPS_PUR_CON })) {
                        // contract:

                        String textContact = "";
                        Vector<String> textsPrices = new Vector<>();
                        Vector<String> textsSalesPrices = new Vector<>();
                        Vector<String> textsSalesFreights = new Vector<>();
                        Vector<String> textsUnits = new Vector<>();
                        
                        try {
                            setCursor(new Cursor(Cursor.WAIT_CURSOR));

                            map = miClient.createReportParams();
                            map.put("nIdYear", dps.getPkYearId());
                            map.put("nIdDoc", dps.getPkDocId());
                            
                            if (SLibUtilities.compareKeys(dps.getDpsTypeKey(), SDataConstantsSys.TRNU_TP_DPS_SAL_CON)) {
                                map.put("sAddressLine1", bprAddressTexts[0]);
                                map.put("sAddressLine2", bprAddressTexts[1]);
                                map.put("sAddressLine3", bprAddressTexts[2]);
                                map.put("sAddressLine4", bprAddressTexts.length > 3 ? bprAddressTexts[3] : "");
                            }
                            else {
                                String[] comBranchAddressTexts = miClient.getSessionXXX().getCurrentCompanyBranch().getDbmsBizPartnerBranchAddressOfficial().obtainAddress(bprAddressFormat, SDataBizPartnerBranchAddress.ADDRESS_4ROWS, includeCountry);
                                map.put("sAddressLine1", comBranchAddressTexts[0] == null || comBranchAddressTexts[0].isEmpty() ? "": comBranchAddressTexts[0]);
                                map.put("sAddressLine2", comBranchAddressTexts[1] == null || comBranchAddressTexts[1].isEmpty() ? "": comBranchAddressTexts[1]);
                                map.put("sAddressLine3", comBranchAddressTexts[2] == null || comBranchAddressTexts[2].isEmpty() ? "": comBranchAddressTexts[2]);
                                map.put("sAddressLine4", comBranchAddressTexts.length > 3 ? comBranchAddressTexts[3] : "");
                            }

                            textsPrices.add("");
                            textsSalesPrices.add("");
                            textsSalesFreights.add("");
                            
                            for (SDataDpsEntry entry : dps.getDbmsDpsEntries()) {
                                if (!entry.getIsDeleted()) {
                                    double price = entry.getOriginalPriceUnitaryCy();
                                    double salesPrice = entry.getSalesPriceUnitaryCy();
                                    double salesFreight = entry.getSalesFreightUnitaryCy();
                                    
                                    if (contractKgAsTon && entry.getFkOriginalUnitId() == SModSysConsts.ITMU_UNIT_KG) {
                                        price *= 1000.0;
                                        salesPrice *= 1000.0;
                                        salesFreight *= 1000.0;
                                    }
                                    
                                    if (SLibUtilities.belongsTo(dps.getDpsTypeKey(), new int[][] {  SDataConstantsSys.TRNU_TP_DPS_SAL_CON })) {
                                    
                                        textsPrices.add(SLibUtilities.translateValueToText(price, miClient.getSessionXXX().getParamsErp().getDecimalsValue(),
                                        dps.getFkCurrencyId() == miClient.getSessionXXX().getParamsErp().getDbmsDataCurrency().getPkCurrencyId() ? SLibConstants.LAN_SPANISH :
                                        SLibConstants.LAN_ENGLISH, currency.getTextSingular(), currency.getTextPlural(), currency.getTextPrefix(), currency.getTextSuffix()));

                                        textsSalesPrices.add(SLibUtilities.translateValueToText(salesPrice, miClient.getSessionXXX().getParamsErp().getDecimalsValue(),
                                        dps.getFkCurrencyId() == miClient.getSessionXXX().getParamsErp().getDbmsDataCurrency().getPkCurrencyId() ? SLibConstants.LAN_SPANISH :
                                        SLibConstants.LAN_ENGLISH, currency.getTextSingular(), currency.getTextPlural(), currency.getTextPrefix(), currency.getTextSuffix()));

                                        textsSalesFreights.add(SLibUtilities.translateValueToText(salesFreight, miClient.getSessionXXX().getParamsErp().getDecimalsValue(),
                                        dps.getFkCurrencyId() == miClient.getSessionXXX().getParamsErp().getDbmsDataCurrency().getPkCurrencyId() ? SLibConstants.LAN_SPANISH :
                                        SLibConstants.LAN_ENGLISH, currency.getTextSingular(), currency.getTextPlural(), currency.getTextPrefix(), currency.getTextSuffix()));
                                    }
                                    if (SLibUtilities.belongsTo(dps.getDpsTypeKey(), new int[][] {  SDataConstantsSys.TRNU_TP_DPS_PUR_CON })) {
                                    
                                        textsPrices.add(SLibUtilities.translateValueToText(price, miClient.getSessionXXX().getParamsErp().getDecimalsValue(),
                                        dps.getFkLanguajeId(), currency.getTextSingular(), currency.getTextPlural(), currency.getTextPrefix(), currency.getTextSuffix()));

                                        textsSalesPrices.add(SLibUtilities.translateValueToText(salesPrice, miClient.getSessionXXX().getParamsErp().getDecimalsValue(),
                                        dps.getFkLanguajeId(), currency.getTextSingular(), currency.getTextPlural(), currency.getTextPrefix(), currency.getTextSuffix()));

                                        textsSalesFreights.add(SLibUtilities.translateValueToText(salesFreight, miClient.getSessionXXX().getParamsErp().getDecimalsValue(),
                                        dps.getFkLanguajeId(), currency.getTextSingular(), currency.getTextPlural(), currency.getTextPrefix(), currency.getTextSuffix()));
                                    }
                                }
                            }
                            
                            map.put("oVectorTextPrice", textsPrices);
                            map.put("oVectorTextSalesPrice", textsSalesPrices);
                            map.put("oVectorTextSalesFreight", textsSalesFreights);

                            textsUnits.add("");
                            
                            for (SDataDpsEntry entry : dps.getDbmsDpsEntries()) {
                                if (!entry.getIsDeleted()) {
                                    double quantity = 0;
                                    SDataUnit unit = null;
                                    
                                    if (contractKgAsTon && entry.getFkOriginalUnitId() == SModSysConsts.ITMU_UNIT_KG) {
                                        quantity = entry.getOriginalQuantity() / 1000.0;
                                        unit = (SDataUnit) SDataUtilities.readRegistry(miClient, SDataConstants.ITMU_UNIT, new int[] { SModSysConsts.ITMU_UNIT_MT_TON }, SLibConstants.EXEC_MODE_SILENT);
                                    }
                                    else {
                                        quantity = entry.getOriginalQuantity();
                                        unit = (SDataUnit) SDataUtilities.readRegistry(miClient, SDataConstants.ITMU_UNIT, new int[] { entry.getFkOriginalUnitId() }, SLibConstants.EXEC_MODE_SILENT);
                                    }
                                    
                                    if (SLibUtilities.belongsTo(dps.getDpsTypeKey(), new int[][] {  SDataConstantsSys.TRNU_TP_DPS_SAL_CON })) {
                                        textsUnits.add(SLibUtilities.translateUnitsToText(quantity, miClient.getSessionXXX().getParamsErp().getDecimalsQuantity(),
                                        dps.getFkCurrencyId() == miClient.getSessionXXX().getParamsErp().getDbmsDataCurrency().getPkCurrencyId() ? SLibConstants.LAN_SPANISH : SLibConstants.LAN_ENGLISH, 
                                        unit.getUnit(), unit.getUnit()));
                                    }
                                    if (SLibUtilities.belongsTo(dps.getDpsTypeKey(), new int[][] {  SDataConstantsSys.TRNU_TP_DPS_PUR_CON })) {
                                        textsUnits.add(SLibUtilities.translateUnitsToText(quantity, miClient.getSessionXXX().getParamsErp().getDecimalsQuantity(),
                                        dps.getFkLanguajeId() , 
                                        unit.getUnit(), unit.getSymbol().toUpperCase()));
                                    }
                                }
                            }
                            
                            map.put("oVectorTextUnit", textsUnits);
                            
                            bprBranchContact = bprBranch.getDbmsBizPartnerBranchContact(new int[] { dps.getFkContactBizPartnerBranchId_n(), dps.getFkContactContactId_n() });
                            
                            if (bprBranchContact == null) {
                                for (int i = 0; i < bprBranch.getDbmsBizPartnerBranchContacts().size(); i++) {
                                    if (bprBranch.getDbmsBizPartnerBranchContacts().get(i).getFkContactTypeId() == SDataConstantsSys.BPSS_TP_CON_PUR && !bprBranch.getDbmsBizPartnerBranchContacts().get(i).getIsDeleted()) {
                                        textContact = bprBranch.getDbmsBizPartnerBranchContacts().get(i).getFirstname() +
                                                (bprBranch.getDbmsBizPartnerBranchContacts().get(i).getFirstname().length() > 0 ? " " : "") +
                                                bprBranch.getDbmsBizPartnerBranchContacts().get(i).getLastname();
                                    }
                                    else if (bprBranch.getDbmsBizPartnerBranchContacts().get(i).getFkContactTypeId() == SDataConstantsSys.BPSS_TP_CON_ADM && !bprBranch.getDbmsBizPartnerBranchContacts().get(i).getIsDeleted()) {
                                        textContact = bprBranch.getDbmsBizPartnerBranchContacts().get(i).getFirstname() +
                                                (bprBranch.getDbmsBizPartnerBranchContacts().get(i).getFirstname().length() > 0 ? " " : "") +
                                                bprBranch.getDbmsBizPartnerBranchContacts().get(i).getLastname();
                                    }

                                    if (!textContact.isEmpty()) {
                                        break;
                                    }
                                }
                            }
                            else {
                                textContact = bprBranchContact.getFirstname() + (bprBranchContact.getFirstname().length() > 0 ? " " : "") + bprBranchContact.getLastname();
                            }

                            SDataBizPartnerBranchContact companyContact = comBranch.getDbmsBizPartnerBranchContactByType(SDataConstantsSys.BPSS_TP_CON_ADM, false);
                            SDataBizPartner supr = (SDataBizPartner) SDataUtilities.readRegistry(miClient, SDataConstants.BPSU_BP, new int[] { dps.getFkSalesSupervisorId_n() }, SLibConstants.EXEC_MODE_SILENT);
                            SDataBizPartner agt = (SDataBizPartner) SDataUtilities.readRegistry(miClient, SDataConstants.BPSU_BP, new int[] { dps.getFkSalesAgentId_n() }, SLibConstants.EXEC_MODE_SILENT);
                            String companyContactName = ""; 
                            String acro = "";
                            if (companyContact != null) {
                                companyContactName = companyContact.getFirstname() + " " + companyContact.getLastname();
                                String aux[] = companyContactName.split(" ");
                                for (String s : aux) {
                                    acro += s.charAt(0); 
                                }
                            }
                            
                            map.put("sContact", textContact.isEmpty() ? bprBranch.getDbmsBizPartner() : textContact);
                            map.put("ctBpCus", SDataConstantsSys.BPSS_CT_BP_CUS);
                            map.put("ctBpSup", SDataConstantsSys.BPSS_CT_BP_SUP);
                            map.put("nFidCtBp", SLibUtilities.compareKeys(dps.getDpsTypeKey(), SDataConstantsSys.TRNU_TP_DPS_SAL_CON) ? SDataConstantsSys.BPSS_CT_BP_CUS : SDataConstantsSys.BPSS_CT_BP_SUP);
                            map.put("oDecimalFormat", miClient.getSessionXXX().getFormatters().getDecimalsValueUnitaryFormatFixed4());
                            map.put("oQuantityFormat", miClient.getSessionXXX().getFormatters().getDecimalsQuantityFormat());
                            map.put("oDateTextFormat", miClient.getSessionXXX().getFormatters().getDateTextFormat());
                            map.put("nFidTpCarBp", SModSysConsts.LOGS_TP_CAR_CAR);
                            map.put("nLogIncotermExw", SModSysConsts.LOGS_INC_EXW);
                            map.put("bPrintTon", contractKgAsTon);
                            map.put("sSignatureCharge", companyContact == null ? null : companyContact.getCharge());
                            map.put("sSignatureName", companyContact == null ? null : SLibUtils.textToAscii(companyContactName));
                            map.put("sSuprAgt", supr == null ? null : SLibUtils.textToAscii(supr.getFirstname() + " " + supr.getLastname()));
                            map.put("sAgt", agt == null ? null : SLibUtils.textToAscii(agt.getFirstname() + " " + agt.getLastname()));
                            if (SLibUtilities.parseInt(SCfgUtils.getParamValue(miClient.getSession().getStatement(), SDataConstantsSys.CFG_PARAM_TRN_DPS_CON_CUSTOM_FMT)) == 1) {
                                map.put("sAcro", acro);
                                if (agt != null) {
                                    if (agt.getPkBizPartnerId() == SLibUtils.parseInt(SCfgUtils.getParamValue(miClient.getSession().getStatement(), SDataConstantsSys.CFG_PARAM_TRN_DPS_CON_CUSTOM_FMT_ACRO))) {
                                        map.put("printAcro", false);
                                    } else {
                                        map.put("printAcro", true);
                                    }
                                } 
                                else {
                                   map.put("printAcro", false); 
                                }
                            }
                            else {
                                 map.put("printAcro", false); 
                                
                            }

                            boolean hasAnalysis = false;
                            boolean isPrint = true;
                            if (! dps.getDbmsDpsEntries().isEmpty() && SLibUtilities.compareKeys(dps.getDpsTypeKey(), SDataConstantsSys.TRNU_TP_DPS_SAL_CON)) {
                                for (int i = 0; i < dps.getDbmsDpsEntries().size(); i++) {
                                    int[] pkEty = new int[] { dps.getDbmsDpsEntries().get(i).getPkYearId(), dps.getDbmsDpsEntries().get(i).getPkDocId(), dps.getDbmsDpsEntries().get(i).getPkEntryId() };
                                    hasAnalysis = ! SDpsQualityUtils.getAnalysisByDocumentEty(miClient.getSession(), dps.getDbmsDpsEntries().get(i).getFkItemId(), pkEty, isPrint, 0).isEmpty();
                                    if (hasAnalysis) {
                                        break;
                                    }
                                }
                            }
                            
                            map.put("bIsSalesContract", hasAnalysis);

                            if (SLibUtilities.belongsTo(dps.getDpsTypeKey(), new int[][] {  SDataConstantsSys.TRNU_TP_DPS_PUR_CON })) {
                                jasperPrint = SDataUtilities.fillReport(miClient, SDataConstantsSys.REP_TRN_CON_PUR, map);
                                jasperViewer = new JasperViewer(jasperPrint, false);
                                jasperViewer.setTitle("Impresión de contrato");
                                jasperViewer.setVisible(true);
                            }
                            else {
                                jasperPrint = SDataUtilities.fillReport(miClient, SDataConstantsSys.REP_TRN_CON, map);
                                jasperViewer = new JasperViewer(jasperPrint, false);
                                jasperViewer.setTitle("Impresión de contrato");
                                jasperViewer.setVisible(true);
                            }
                        }
                        catch (Exception e) {
                            SLibUtilities.renderException(this, e);
                        }
                        finally {
                            setCursor(Cursor.getDefaultCursor());
                        }
                    }
                    else if (SLibUtilities.compareKeys(dps.getDpsTypeKey(), SDataConstantsSys.TRNU_TP_DPS_SAL_EST)) {
                        String textContact = "";
                        Vector<String> textsPrices = new Vector<>();
                        Vector<String> textsSalesPrices = new Vector<>();
                        Vector<String> textsSalesFreights = new Vector<>();
                        Vector<String> textsUnits = new Vector<>();

                        try {
                            setCursor(new Cursor(Cursor.WAIT_CURSOR)); 
                            
                            map = miClient.createReportParams();
                            map.put("nIdYear", dps.getPkYearId());
                            map.put("nIdDoc", dps.getPkDocId());
                            miClient.getSessionXXX().getCurrentCompany().getDbmsDataCompany().getDbmsBizPartnerBranches();
                            
                            for (int i = 0; i < company.getDbmsBizPartnerBranches().size(); i++ ) {
                                if (company.getDbmsBizPartnerBranches().get(i).getPkBizPartnerBranchId() == dps.getFkCompanyBranchId()) {
                                    comAddressTexts = company.getDbmsBizPartnerBranches().get(i).getDbmsBizPartnerBranchAddresses().get(0).obtainAddress(bprAddressFormat, SDataBizPartnerBranchAddress.ADDRESS_4ROWS, includeCountry);
                                    map.put("sAddressLine1", comAddressTexts[0] == null || comAddressTexts[0].isEmpty() ? "": comAddressTexts[0]);
                                    map.put("sAddressLine2", comAddressTexts[1] == null || comAddressTexts[1].isEmpty() ? "": comAddressTexts[1]);
                                    map.put("sAddressLine3", comAddressTexts[2].toUpperCase() == null || comAddressTexts[2].isEmpty() ? "": comAddressTexts[2].toUpperCase());
                                    map.put("sAddressLine4", comAddressTexts.length > 3 ? comAddressTexts[3] : "");
                                    map.put("sFiscalIdBp", miClient.getSessionXXX().getCurrentCompany().getDbmsDataCompany().getFiscalId());
                                    map.put("sTelephone", company.getDbmsBizPartnerBranches().get(i).getDbmsBizPartnerBranchContacts().get(0).getAuxTelephoneNumbers());
                                    break;
                                }
                            }

                            textsPrices.add("");
                            textsSalesPrices.add("");
                            textsSalesFreights.add("");

                            for (SDataDpsEntry entry : dps.getDbmsDpsEntries()) {
                                if (!entry.getIsDeleted()) {
                                    double price = entry.getOriginalPriceUnitaryCy();
                                    double salesPrice = entry.getSalesPriceUnitaryCy();
                                    double salesFreight = entry.getSalesFreightUnitaryCy();

                                    textsPrices.add(SLibUtilities.translateValueToText(price, miClient.getSessionXXX().getParamsErp().getDecimalsValue(),
                                    dps.getFkCurrencyId() == miClient.getSessionXXX().getParamsErp().getDbmsDataCurrency().getPkCurrencyId() ? SLibConstants.LAN_SPANISH :
                                    SLibConstants.LAN_ENGLISH, currency.getTextSingular(), currency.getTextPlural(), currency.getTextPrefix(), currency.getTextSuffix()));

                                    textsSalesPrices.add(SLibUtilities.translateValueToText(salesPrice, miClient.getSessionXXX().getParamsErp().getDecimalsValue(),
                                    dps.getFkCurrencyId() == miClient.getSessionXXX().getParamsErp().getDbmsDataCurrency().getPkCurrencyId() ? SLibConstants.LAN_SPANISH :
                                    SLibConstants.LAN_ENGLISH, currency.getTextSingular(), currency.getTextPlural(), currency.getTextPrefix(), currency.getTextSuffix()));

                                    textsSalesFreights.add(SLibUtilities.translateValueToText(salesFreight, miClient.getSessionXXX().getParamsErp().getDecimalsValue(),
                                    dps.getFkCurrencyId() == miClient.getSessionXXX().getParamsErp().getDbmsDataCurrency().getPkCurrencyId() ? SLibConstants.LAN_SPANISH :
                                    SLibConstants.LAN_ENGLISH, currency.getTextSingular(), currency.getTextPlural(), currency.getTextPrefix(), currency.getTextSuffix()));
                                }
                            }

                            map.put("oVectorTextPrice", textsPrices);
                            map.put("oVectorTextSalesPrice", textsSalesPrices);
                            map.put("oVectorTextSalesFreight", textsSalesFreights);

                            textsUnits.add("");

                            for (SDataDpsEntry entry : dps.getDbmsDpsEntries()) {
                                if (!entry.getIsDeleted()) {
                                    double quantity = 0;
                                    SDataUnit unit = null;
                                    quantity = entry.getOriginalQuantity();
                                    unit = (SDataUnit) SDataUtilities.readRegistry(miClient, SDataConstants.ITMU_UNIT, new int[] { entry.getFkOriginalUnitId() }, SLibConstants.EXEC_MODE_SILENT);
                                    
                                    textsUnits.add(SLibUtilities.translateUnitsToText(quantity, miClient.getSessionXXX().getParamsErp().getDecimalsQuantity(),
                                    dps.getFkCurrencyId() == miClient.getSessionXXX().getParamsErp().getDbmsDataCurrency().getPkCurrencyId() ? SLibConstants.LAN_SPANISH : SLibConstants.LAN_ENGLISH, 
                                    unit.getUnit(), unit.getUnit()));
                                }
                            }

                            map.put("oVectorTextUnit", textsUnits);

                            bprBranchContact = bprBranch.getDbmsBizPartnerBranchContact(new int[] { dps.getFkContactBizPartnerBranchId_n(), dps.getFkContactContactId_n() });
                            
                            if (bprBranchContact == null) {
                                for (int i = 0; i < bprBranch.getDbmsBizPartnerBranchContacts().size(); i++) {
                                    if (bprBranch.getDbmsBizPartnerBranchContacts().get(i).getFkContactTypeId() == SDataConstantsSys.BPSS_TP_CON_ADM && !bprBranch.getDbmsBizPartnerBranchContacts().get(i).getIsDeleted()) {
                                        textContact = bprBranch.getDbmsBizPartnerBranchContacts().get(i).getFirstname() +
                                                (bprBranch.getDbmsBizPartnerBranchContacts().get(i).getFirstname().length() > 0 ? " " : "") +
                                                bprBranch.getDbmsBizPartnerBranchContacts().get(i).getLastname();
                                    }

                                    if (!textContact.isEmpty()) {
                                        break;
                                    }
                                }
                            }
                            else {
                                textContact = bprBranchContact.getFirstname() + (bprBranchContact.getFirstname().length() > 0 ? " " : "") + bprBranchContact.getLastname();
                            }

                            map.put("sContact", textContact.isEmpty() ? bprBranch.getDbmsBizPartner() : textContact);
                            map.put("ctBpCus", SDataConstantsSys.BPSS_CT_BP_CUS);
                            map.put("ctBpSup", SDataConstantsSys.BPSS_CT_BP_SUP);
                            map.put("nFidCtBp", SLibUtilities.compareKeys(dps.getDpsTypeKey(), SDataConstantsSys.TRNU_TP_DPS_SAL_CON) ? SDataConstantsSys.BPSS_CT_BP_CUS : SDataConstantsSys.BPSS_CT_BP_SUP);
                            map.put("oDecimalFormat", miClient.getSessionXXX().getFormatters().getDecimalsValueUnitaryFormatFixed4());
                            map.put("oQuantityFormat", miClient.getSessionXXX().getFormatters().getDecimalsQuantityFormat());
                            map.put("oDateTextFormat", miClient.getSessionXXX().getFormatters().getDateTextFormat());
                            map.put("nFidTpCarBp", SModSysConsts.LOGS_TP_CAR_CAR);
                            map.put("nLogIncotermExw", SModSysConsts.LOGS_INC_EXW);
                            if (JOptionPane.showConfirmDialog(this, "Desea incluir una imagen en el reporte", "Cargar imagen", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                                map.put("imgItem", "" + getRouteImgReport());
                            }

                            map.put("bPrintTon", contractKgAsTon);

                            jasperPrint = SDataUtilities.fillReport(miClient, SDataConstantsSys.REP_TRN_EST, map);
                            jasperViewer = new JasperViewer(jasperPrint, false);
                            jasperViewer.setTitle("Impresión de cotización");
                            jasperViewer.setVisible(true);
                        }
                        catch (Exception e) {
                            SLibUtilities.renderException(this, e);
                        }
                        finally {
                            setCursor(Cursor.getDefaultCursor());
                        }
                    }
                }
            }
        }
    }
    
    private void actionPrintEnglish(final boolean contractKgAsTon) {
        if ((!contractKgAsTon && jbPrintEnglish.isEnabled()) || (contractKgAsTon && jbPrintContractKgAsTon.isEnabled())) {
            if (isRowSelected()) {
                SDataDps dps = (SDataDps) SDataUtilities.readRegistry(miClient, SDataConstants.TRN_DPS, moTablePane.getSelectedTableRow().getPrimaryKey(), SLibConstants.EXEC_MODE_SILENT);

                if (dps.getDbmsDataCfd() != null) {
                    try {
                        SCfdUtils.printCfdEnglish(miClient, dps.getDbmsDataCfd(), SLibConstants.UNDEFINED, SDataConstantsPrint.PRINT_MODE_VIEWER, 1, false);
                    }
                    catch (Exception e) {
                        SLibUtilities.renderException(this, e);
                    }
                }
                else {
                    SDataBizPartner company = miClient.getSessionXXX().getCompany().getDbmsDataCompany();
                    SDataBizPartnerBranch comBranch = (SDataBizPartnerBranch) SDataUtilities.readRegistry(miClient, SDataConstants.BPSU_BPB, new int[] { dps.getFkCompanyBranchId() }, SLibConstants.EXEC_MODE_SILENT);
                    SDataBizPartnerBranch bprBranch = (SDataBizPartnerBranch) SDataUtilities.readRegistry(miClient, SDataConstants.BPSU_BPB, new int[] { dps.getFkBizPartnerBranchId() }, SLibConstants.EXEC_MODE_SILENT);
                    SDataBizPartnerBranchAddress bprBranchAddress = (SDataBizPartnerBranchAddress) SDataUtilities.readRegistry(miClient, SDataConstants.BPSU_BPB_ADD, new int [] { dps.getFkBizPartnerBranchId(), dps.getFkBizPartnerBranchAddressId() }, SLibConstants.EXEC_MODE_SILENT);
                    SDataBizPartnerBranchContact comBranchContact = null;
                    SDataBizPartnerBranchContact bprBranchContact = null;
                    SDataCurrency currency = (SDataCurrency) SDataUtilities.readRegistry(miClient, SDataConstants.CFGU_CUR, new int[] { dps.getFkCurrencyId() }, SLibConstants.EXEC_MODE_SILENT);

                    int comAddressFormat = 0; // standard or US style
                    int bprAddressFormat = 0; // standard or US style
                    boolean includeCountry = false;
                    
                    if (comBranch.getFkAddressFormatTypeId_n() != SLibConstants.UNDEFINED) {
                        comAddressFormat = comBranch.getFkAddressFormatTypeId_n();
                    }
                    else {
                        comAddressFormat = miClient.getSessionXXX().getParamsCompany().getFkDefaultAddressFormatTypeId_n();
                    }
                    
                    if (bprBranch.getFkAddressFormatTypeId_n() != SLibConstants.UNDEFINED) {
                        bprAddressFormat = bprBranch.getFkAddressFormatTypeId_n();
                    }
                    else {
                        bprAddressFormat = miClient.getSessionXXX().getParamsCompany().getFkDefaultAddressFormatTypeId_n();
                    }
                    
                    if (bprBranchAddress.getFkCountryId_n() == comBranch.getDbmsBizPartnerBranchAddressOfficial().getFkCountryId_n()) {
                        includeCountry = false;
                    }
                    else {
                        includeCountry = true;
                    }

                    String[] comAddressTexts = comBranch.getDbmsBizPartnerBranchAddressOfficial().obtainAddress(comAddressFormat, SDataBizPartnerBranchAddress.ADDRESS_4ROWS, includeCountry);
                    String[] bprAddressTexts = bprBranch.getDbmsBizPartnerBranchAddressOfficial().obtainAddress(bprAddressFormat, SDataBizPartnerBranchAddress.ADDRESS_4ROWS, includeCountry);
                    String[] dvyAddressTexts = bprBranchAddress.obtainAddress(bprAddressFormat, SDataBizPartnerBranchAddress.ADDRESS_4ROWS, includeCountry);

                    Map<String, Object> map = null;
                    JasperPrint jasperPrint = null;
                    JasperViewer jasperViewer = null;
                    
                    if (SLibUtilities.belongsTo(dps.getDpsTypeKey(), new int[][] { SDataConstantsSys.TRNU_TP_DPS_SAL_ORD, SDataConstantsSys.TRNU_TP_DPS_PUR_ORD })) {
                        // order:

                        if (SLibUtilities.compareKeys(dps.getDpsTypeKey(), SDataConstantsSys.TRNU_TP_DPS_PUR_ORD) && !dps.getIsAuthorized()) {
                            miClient.showMsgBoxWarning("No se puede imprimir el documento porque su estatus es:\n-" + dps.getDbmsAuthorizationStatusName() + ".");
                        }
                        else {
                            try {
                                setCursor(new Cursor(Cursor.WAIT_CURSOR));
                                
                                String sDbName = null;
                                STrnUtilities.createReportOrder(miClient, null, dps, SDataConstantsPrint.PRINT_MODE_VIEWER, sDbName);
                            }
                            catch (Exception e) {
                                SLibUtilities.renderException(this, e);
                            }
                            finally {
                                setCursor(Cursor.getDefaultCursor());
                            }
                        }
                    }
                    else if (SLibUtilities.compareKeys(dps.getDpsTypeKey(), SDataConstantsSys.TRNU_TP_DPS_SAL_INV)) {
                        // sales invoice:

                        try {
                            setCursor(new Cursor(Cursor.WAIT_CURSOR));
                            
                            if (company.getFiscalId().equals(DCfdConsts.RFC_GEN_INT)) {
                                // international company:
                                
                                comAddressTexts = comBranch.getDbmsBizPartnerBranchAddressOfficial().obtainAddress(comAddressFormat, SDataBizPartnerBranchAddress.ADDRESS_2ROWS, includeCountry);
                                bprAddressTexts = bprBranch.getDbmsBizPartnerBranchAddressOfficial().obtainAddress(bprAddressFormat, SDataBizPartnerBranchAddress.ADDRESS_2ROWS, includeCountry);
                                dvyAddressTexts = bprBranchAddress.obtainAddress(bprAddressFormat, SDataBizPartnerBranchAddress.ADDRESS_2ROWS, includeCountry);
                                
                                SDataBizPartnerBranchContact bprBranchContactForPhone = company.getDbmsBizPartnerBranchHq().getDbmsBizPartnerBranchContacts().get(0);
                                bprBranchContact = bprBranch.getDbmsBizPartnerBranchContacts().size() <= 1 ? null : bprBranch.getDbmsBizPartnerBranchContacts().get(1);

                                map = miClient.createReportParams();
                                map.put("nDpsYearId", dps.getPkYearId());
                                map.put("nDpsDocId", (long) dps.getPkDocId());
                                map.put("sDpsNumber", dps.getDpsNumber());
                                map.put("tDpsDate", dps.getDate());
                                map.put("nDpsDueDays", dps.getDaysOfCredit());
                                
                                switch (company.getFiscalFrgId()) {
                                    case "32089791613":
                                        // Tron USA, Inc.:
                                        map.put("sDpsNote1", "");
                                        map.put("sDpsNote2", "<p><b>PLEASE WIRE TRANSFER TO THE FOLLOWING BANK ACCOUNT NUMBER:</b></p>"
                                                + "<p>BANK OF AMERICA</p>"
                                                + "<p>ACCOUNT NAME: TRON USA INC</p>"
                                                + "<p>ACCOUNT NUMBER: 4881 2043 2992</p>"
                                                + "<p>ROUTING NUMBER: 113000023 / 111000025</p>"
                                                + "<p>WIRE: 026009593</p>"
                                                /* Set additional info if required:
                                                + "<br>"
                                                + "<p>PLEASE SEND CHECKS TO 1546 CHIA WAY LOS ANGELES CA 90041 USA</p>"
                                                + "<p>If you have any questions about this invoice, please contact: jacinta@simplefoods.mx</p>"
                                                */
                                        );
                                        break;
                                        
                                    default:
                                        // Saporis International, Inc.:
                                        map.put("sDpsNote1", "If any fees are not received by Saporis International by the due date, those fees may accrue late interest at a rate of 1.5% of the outstanding balance per month or the maximum rate permitted by the law, whichever is lower.");
                                        map.put("sDpsNote2", "<p><b>PLEASE WIRE TRANSFER TO THE FOLLOWING BANK ACCOUNT NUMBER:</b></p>"
                                                + "<p>BANK OF AMERICA</p>"
                                                + "<p>ACCOUNT NAME: SAPORIS INTERNATIONAL INC</p>"
                                                + "<p>ACCOUNT NUMBER: 325143301493</p>"
                                                + "<p>ROUTING NUMBER: 121000358</p>"
                                                + "<p>WIRE: 026009593</p>"
                                                + "<br>"
                                                + "<p>PLEASE SEND CHECKS TO CALIFORNIA ADRESS 251 SOUTH LAKE AVENUE SUITE 800 PASADENA, CA 91101 USA</p>"
                                                + "<p>If you have any questions about this invoice, please contact: jacinta@simplefoods.mx</p>"
                                        );
                                }
                                
                                map.put("sPONumber", dps.getNumberReference());
                                map.put("sONumber", "");
                                
                                map.put("sIssName", company.getBizPartner());
                                map.put("sIssAddress1", comAddressTexts[0]);
                                map.put("sIssAddress2", comAddressTexts[1]);
                                
                                SDataBizPartner customer = (SDataBizPartner) SDataUtilities.readRegistry(miClient, SDataConstants.BPSU_BP, new int[] { dps.getFkBizPartnerId_r() }, SLibConstants.EXEC_MODE_SILENT);
                                map.put("sCusNumber", customer.getDbmsCategorySettingsCus().getKey());
                                map.put("sCusName", customer.getBizPartner());
                                map.put("sCusAddress1", bprAddressTexts[0]);
                                map.put("sCusAddress2", bprAddressTexts[1]);
                                
                                map.put("sDvyName", customer.getBizPartner());
                                map.put("sDvyAddress1", dvyAddressTexts[0]);
                                map.put("sDvyAddress2", dvyAddressTexts[1]);
                                
                                map.put("sDvyPhone", bprBranchContactForPhone.getAuxTelephoneNumbers());
                                map.put("sDvyContact", bprBranchContact == null ? "" : bprBranchContact.getContact());
                                
                                map.put("sCurCode", miClient.getSession().getSessionCustom().getCurrencyCode(new int[] { dps.getFkCurrencyId() }));
                                
                                map.put("sValueText", SLibUtilities.translateValueToText(dps.getTotalCy_r(), 2,
                                    dps.getFkCurrencyId() == miClient.getSessionXXX().getParamsErp().getDbmsDataCurrency().getPkCurrencyId() ? SLibConstants.LAN_SPANISH :
                                    SLibConstants.LAN_ENGLISH, currency.getTextSingular(), currency.getTextPlural(), currency.getTextPrefix(), currency.getTextSuffix()));

                                jasperPrint = SDataUtilities.fillReport(miClient, SDataConstantsSys.REP_TRN_DPS_US, map);
                                jasperViewer = new JasperViewer(jasperPrint, false);
                                jasperViewer.setTitle("Invoice printing");
                                jasperViewer.setVisible(true);
                            }
                            else {
                                // national company:
                                
                                comBranchContact = company.getDbmsBizPartnerBranchHq().getDbmsBizPartnerBranchContacts().size() <= 1 ? null :
                                        company.getDbmsBizPartnerBranchHq().getDbmsBizPartnerBranchContacts().get(1);

                                map = miClient.createReportParams();
                                map.put("nIdYear", dps.getPkYearId());
                                map.put("nIdDoc", dps.getPkDocId());
                                map.put("sAddressLine1", bprAddressTexts[0]);
                                map.put("sAddressLine2", bprAddressTexts[1]);
                                map.put("sAddressLine3", bprAddressTexts[2]);
                                map.put("sAddressLine4", bprAddressTexts.length > 3 ? bprAddressTexts[3] : "");
                                map.put("sAddressDelivery1", dvyAddressTexts[0].compareTo(bprAddressTexts[0]) == 0 ? "": dvyAddressTexts[0]);
                                map.put("sAddressDelivery2", dvyAddressTexts[1].compareTo(bprAddressTexts[1]) == 0 ? "DOMICILIO DEL CLIENTE": dvyAddressTexts[1]);
                                map.put("sAddressDelivery3", dvyAddressTexts[2].compareTo(bprAddressTexts[2]) == 0 ? "": dvyAddressTexts[2]);
                                map.put("sAddressDelivery4", dvyAddressTexts.length > 3 && bprAddressTexts.length > 3 ?
                                    dvyAddressTexts[3].compareTo(bprAddressTexts[3]) == 0 ? "" : dvyAddressTexts[3] : "");
                                map.put("nBizPartnerCategory", SDataConstantsSys.BPSS_CT_BP_CUS);
                                map.put("sValueText", SLibUtilities.translateValueToText(dps.getTotalCy_r(), 2,
                                    dps.getFkCurrencyId() == miClient.getSessionXXX().getParamsErp().getDbmsDataCurrency().getPkCurrencyId() ? SLibConstants.LAN_SPANISH :
                                    SLibConstants.LAN_ENGLISH, currency.getTextSingular(), currency.getTextPlural(), currency.getTextPrefix(), currency.getTextSuffix()));
                                map.put("sErpCurrencyKey", miClient.getSessionXXX().getParamsErp().getDbmsDataCurrency().getKey());
                                map.put("bShowBackground", false);
                                map.put("sManagerFinance", comBranchContact == null ? "" : SLibUtilities.textTrim(comBranchContact.getContactPrefix() + " " + comBranchContact.getFirstname() + " " + comBranchContact.getLastname()));

                                jasperPrint = SDataUtilities.fillReport(miClient, SDataConstantsSys.REP_TRN_DPS, map);
                                jasperViewer = new JasperViewer(jasperPrint, false);
                                jasperViewer.setTitle("Impresión de factura");
                                jasperViewer.setVisible(true);
                            }
                        }
                        catch (Exception e) {
                            SLibUtilities.renderException(this, e);
                        }
                        finally {
                            setCursor(Cursor.getDefaultCursor());
                        }
                    }
                    else if (SLibUtilities.compareKeys(dps.getDpsTypeKey(), SDataConstantsSys.TRNU_TP_DPS_SAL_CN)) {
                        // sales credit note:

                        try {
                            setCursor(new Cursor(Cursor.WAIT_CURSOR));
                            
                            comBranchContact = company.getDbmsBizPartnerBranchHq().getDbmsBizPartnerBranchContacts().size() <= 1 ? null :
                                    company.getDbmsBizPartnerBranchHq().getDbmsBizPartnerBranchContacts().get(1);

                            map = miClient.createReportParams();
                            map.put("nIdYear", dps.getPkYearId());
                            map.put("nIdDoc", dps.getPkDocId());
                            map.put("sAddressLine1", bprAddressTexts[0]);
                            map.put("sAddressLine2", bprAddressTexts[1]);
                            map.put("sAddressLine3", bprAddressTexts[2]);
                            map.put("sAddressLine4", bprAddressTexts.length > 3 ? bprAddressTexts[3] : "");
                            map.put("nBizPartnerCategory", SDataConstantsSys.BPSS_CT_BP_CUS);
                            map.put("sValueText", SLibUtilities.translateValueToText(dps.getTotalCy_r(), 2,
                                dps.getFkCurrencyId() == miClient.getSessionXXX().getParamsErp().getDbmsDataCurrency().getPkCurrencyId() ? SLibConstants.LAN_SPANISH :
                                SLibConstants.LAN_ENGLISH, currency.getTextSingular(), currency.getTextPlural(), currency.getTextPrefix(), currency.getTextSuffix()));
                            map.put("sErpCurrencyKey", miClient.getSessionXXX().getParamsErp().getDbmsDataCurrency().getKey());
                            map.put("bShowBackground", false);
                            map.put("sManagerFinance", comBranchContact == null ? "" : SLibUtilities.textTrim(comBranchContact.getContactPrefix() + " " + comBranchContact.getFirstname() + " " + comBranchContact.getLastname()));

                            jasperPrint = SDataUtilities.fillReport(miClient, SDataConstantsSys.REP_TRN_DPS_ADJ, map);
                            jasperViewer = new JasperViewer(jasperPrint, false);
                            jasperViewer.setTitle("Impresión de nota de crédito");
                            jasperViewer.setVisible(true);
                        }
                        catch (Exception e) {
                            SLibUtilities.renderException(this, e);
                        }
                        finally {
                            setCursor(Cursor.getDefaultCursor());
                        }
                    }
                    else if (SLibUtilities.belongsTo(dps.getDpsTypeKey(), new int[][] { SDataConstantsSys.TRNU_TP_DPS_SAL_CON, SDataConstantsSys.TRNU_TP_DPS_PUR_CON })) {
                        // contract:

                        String textContact = "";
                        Vector<String> textsPrices = new Vector<>();
                        Vector<String> textsSalesPrices = new Vector<>();
                        Vector<String> textsSalesFreights = new Vector<>();
                        Vector<String> textsUnits = new Vector<>();
                        
                        try {
                            setCursor(new Cursor(Cursor.WAIT_CURSOR));

                            map = miClient.createReportParams();
                            map.put("nIdYear", dps.getPkYearId());
                            map.put("nIdDoc", dps.getPkDocId());
                            
                            if (SLibUtilities.compareKeys(dps.getDpsTypeKey(), SDataConstantsSys.TRNU_TP_DPS_SAL_CON)) {
                                map.put("sAddressLine1", bprAddressTexts[0]);
                                map.put("sAddressLine2", bprAddressTexts[1]);
                                map.put("sAddressLine3", bprAddressTexts[2]);
                                map.put("sAddressLine4", bprAddressTexts.length > 3 ? bprAddressTexts[3] : "");
                            }
                            else {
                                String[] comBranchAddressTexts = miClient.getSessionXXX().getCurrentCompanyBranch().getDbmsBizPartnerBranchAddressOfficial().obtainAddress(bprAddressFormat, SDataBizPartnerBranchAddress.ADDRESS_4ROWS, includeCountry);
                                map.put("sAddressLine1", comBranchAddressTexts[0] == null || comBranchAddressTexts[0].isEmpty() ? "": comBranchAddressTexts[0]);
                                map.put("sAddressLine2", comBranchAddressTexts[1] == null || comBranchAddressTexts[1].isEmpty() ? "": comBranchAddressTexts[1]);
                                map.put("sAddressLine3", comBranchAddressTexts[2] == null || comBranchAddressTexts[2].isEmpty() ? "": comBranchAddressTexts[2]);
                                map.put("sAddressLine4", comBranchAddressTexts.length > 3 ? comBranchAddressTexts[3] : "");
                            }

                            textsPrices.add("");
                            textsSalesPrices.add("");
                            textsSalesFreights.add("");
                            
                            for (SDataDpsEntry entry : dps.getDbmsDpsEntries()) {
                                if (!entry.getIsDeleted()) {
                                    double price = entry.getOriginalPriceUnitaryCy();
                                    double salesPrice = entry.getSalesPriceUnitaryCy();
                                    double salesFreight = entry.getSalesFreightUnitaryCy();
                                    
                                    if (contractKgAsTon && entry.getFkOriginalUnitId() == SModSysConsts.ITMU_UNIT_KG) {
                                        price *= 1000.0;
                                        salesPrice *= 1000.0;
                                        salesFreight *= 1000.0;
                                    }
                                    
                                    textsPrices.add(SLibUtilities.translateValueToText(price, miClient.getSessionXXX().getParamsErp().getDecimalsValue(),
                                    dps.getFkCurrencyId() == miClient.getSessionXXX().getParamsErp().getDbmsDataCurrency().getPkCurrencyId() ? SLibConstants.LAN_SPANISH :
                                    SLibConstants.LAN_ENGLISH, currency.getTextSingular(), currency.getTextPlural(), currency.getTextPrefix(), currency.getTextSuffix()));
                                    
                                    textsSalesPrices.add(SLibUtilities.translateValueToText(salesPrice, miClient.getSessionXXX().getParamsErp().getDecimalsValue(),
                                    dps.getFkCurrencyId() == miClient.getSessionXXX().getParamsErp().getDbmsDataCurrency().getPkCurrencyId() ? SLibConstants.LAN_SPANISH :
                                    SLibConstants.LAN_ENGLISH, currency.getTextSingular(), currency.getTextPlural(), currency.getTextPrefix(), currency.getTextSuffix()));

                                    textsSalesFreights.add(SLibUtilities.translateValueToText(salesFreight, miClient.getSessionXXX().getParamsErp().getDecimalsValue(),
                                    dps.getFkCurrencyId() == miClient.getSessionXXX().getParamsErp().getDbmsDataCurrency().getPkCurrencyId() ? SLibConstants.LAN_SPANISH :
                                    SLibConstants.LAN_ENGLISH, currency.getTextSingular(), currency.getTextPlural(), currency.getTextPrefix(), currency.getTextSuffix()));
                                }
                            }

                            map.put("oVectorTextPrice", textsPrices);
                            map.put("oVectorTextSalesPrice", textsSalesPrices);
                            map.put("oVectorTextSalesFreight", textsSalesFreights);

                            textsUnits.add("");
                            
                            for (SDataDpsEntry entry : dps.getDbmsDpsEntries()) {
                                if (!entry.getIsDeleted()) {
                                    double quantity = 0;
                                    SDataUnit unit = null;
                                    
                                    if (contractKgAsTon && entry.getFkOriginalUnitId() == SModSysConsts.ITMU_UNIT_KG) {
                                        quantity = entry.getOriginalQuantity() / 1000.0;
                                        unit = (SDataUnit) SDataUtilities.readRegistry(miClient, SDataConstants.ITMU_UNIT, new int[] { SModSysConsts.ITMU_UNIT_MT_TON }, SLibConstants.EXEC_MODE_SILENT);
                                    }
                                    else {
                                        quantity = entry.getOriginalQuantity();
                                        unit = (SDataUnit) SDataUtilities.readRegistry(miClient, SDataConstants.ITMU_UNIT, new int[] { entry.getFkOriginalUnitId() }, SLibConstants.EXEC_MODE_SILENT);
                                    }
                                    
                                    textsUnits.add(SLibUtilities.translateUnitsToText(quantity, miClient.getSessionXXX().getParamsErp().getDecimalsQuantity(),
                                    dps.getFkCurrencyId() == miClient.getSessionXXX().getParamsErp().getDbmsDataCurrency().getPkCurrencyId() ? SLibConstants.LAN_SPANISH : SLibConstants.LAN_ENGLISH, 
                                    unit.getUnit(), unit.getUnit()));
                                }
                            }                                
                            
                            map.put("oVectorTextUnit", textsUnits);
                            
                            bprBranchContact = bprBranch.getDbmsBizPartnerBranchContact(new int[] { dps.getFkContactBizPartnerBranchId_n(), dps.getFkContactContactId_n() });
                            
                            if (bprBranchContact == null) {
                                for (int i = 0; i < bprBranch.getDbmsBizPartnerBranchContacts().size(); i++) {
                                    if (bprBranch.getDbmsBizPartnerBranchContacts().get(i).getFkContactTypeId() == SDataConstantsSys.BPSS_TP_CON_PUR && !bprBranch.getDbmsBizPartnerBranchContacts().get(i).getIsDeleted()) {
                                        textContact = bprBranch.getDbmsBizPartnerBranchContacts().get(i).getFirstname() +
                                                (bprBranch.getDbmsBizPartnerBranchContacts().get(i).getFirstname().length() > 0 ? " " : "") +
                                                bprBranch.getDbmsBizPartnerBranchContacts().get(i).getLastname();
                                    }
                                    else if (bprBranch.getDbmsBizPartnerBranchContacts().get(i).getFkContactTypeId() == SDataConstantsSys.BPSS_TP_CON_ADM && !bprBranch.getDbmsBizPartnerBranchContacts().get(i).getIsDeleted()) {
                                        textContact = bprBranch.getDbmsBizPartnerBranchContacts().get(i).getFirstname() +
                                                (bprBranch.getDbmsBizPartnerBranchContacts().get(i).getFirstname().length() > 0 ? " " : "") +
                                                bprBranch.getDbmsBizPartnerBranchContacts().get(i).getLastname();
                                    }

                                    if (!textContact.isEmpty()) {
                                        break;
                                    }
                                }
                            }
                            else {
                                textContact = bprBranchContact.getFirstname() + (bprBranchContact.getFirstname().length() > 0 ? " " : "") + bprBranchContact.getLastname();
                            }
                            SDataBizPartnerBranchContact companyContact = comBranch.getDbmsBizPartnerBranchContactByType(SDataConstantsSys.BPSS_TP_CON_ADM, false);
                            SDataBizPartner supr = (SDataBizPartner) SDataUtilities.readRegistry(miClient, SDataConstants.BPSU_BP, new int[] { dps.getFkSalesSupervisorId_n() }, SLibConstants.EXEC_MODE_SILENT);
                            SDataBizPartner agt = (SDataBizPartner) SDataUtilities.readRegistry(miClient, SDataConstants.BPSU_BP, new int[] { dps.getFkSalesAgentId_n() }, SLibConstants.EXEC_MODE_SILENT);
                            String companyContactName = ""; 
                            String acro = "";
                            if (companyContact != null) {
                                companyContactName = companyContact.getFirstname() + " " + companyContact.getLastname();
                                String aux[] = companyContactName.split(" ");
                                for (String s : aux) {
                                    acro += s.charAt(0); 
                                }
                            }                            

                            map.put("sContact", textContact.isEmpty() ? bprBranch.getDbmsBizPartner() : textContact);
                            map.put("ctBpCus", SDataConstantsSys.BPSS_CT_BP_CUS);
                            map.put("ctBpSup", SDataConstantsSys.BPSS_CT_BP_SUP);
                            map.put("nFidCtBp", SLibUtilities.compareKeys(dps.getDpsTypeKey(), SDataConstantsSys.TRNU_TP_DPS_SAL_CON) ? SDataConstantsSys.BPSS_CT_BP_CUS : SDataConstantsSys.BPSS_CT_BP_SUP);
                            map.put("oDecimalFormat", miClient.getSessionXXX().getFormatters().getDecimalsValueUnitaryFormatFixed4());
                            map.put("oQuantityFormat", miClient.getSessionXXX().getFormatters().getDecimalsQuantityFormat());
                            map.put("oDateTextFormat", miClient.getSessionXXX().getFormatters().getDateTextFormat());
                            map.put("nFidTpCarBp", SModSysConsts.LOGS_TP_CAR_CAR);
                            map.put("nLogIncotermExw", SModSysConsts.LOGS_INC_EXW);
                            map.put("bPrintTon", contractKgAsTon);
                            map.put("sSignatureCharge", companyContact == null ? null : companyContact.getCharge());
                            map.put("sAgt", agt == null ? null : SLibUtils.textToAscii(agt.getFirstname() + " " + agt.getLastname()));
                            map.put("lan", SLibConstants.LAN_ENGLISH);
                            map.put("sAcro", acro);
                            if (agt.getPkBizPartnerId() == SLibUtils.parseInt(SCfgUtils.getParamValue(miClient.getSession().getStatement(), SDataConstantsSys.CFG_PARAM_TRN_DPS_CON_CUSTOM_FMT_ACRO))) {
                                map.put("printAcro", false);
                            } else {
                                map.put("printAcro", true);
                            }

                            boolean hasAnalysis = false;
                            boolean isPrint = true;
                            if (! dps.getDbmsDpsEntries().isEmpty() && SLibUtilities.compareKeys(dps.getDpsTypeKey(), SDataConstantsSys.TRNU_TP_DPS_SAL_CON)) {
                                for (int i = 0; i < dps.getDbmsDpsEntries().size(); i++) {
                                    int[] pkEty = new int[] { dps.getDbmsDpsEntries().get(i).getPkYearId(), dps.getDbmsDpsEntries().get(i).getPkDocId(), dps.getDbmsDpsEntries().get(i).getPkEntryId() };
                                    hasAnalysis = ! SDpsQualityUtils.getAnalysisByDocumentEty(miClient.getSession(), dps.getDbmsDpsEntries().get(i).getFkItemId(), pkEty, isPrint, 0).isEmpty();
                                    if (hasAnalysis) {
                                        break;
                                    }
                                }
                            }
                            
                            map.put("bIsSalesContract", hasAnalysis);

                            jasperPrint = SDataUtilities.fillReport(miClient, SDataConstantsSys.REP_TRN_CON, map);
                            jasperViewer = new JasperViewer(jasperPrint, false);
                            jasperViewer.setTitle("Impresión de contrato");
                            jasperViewer.setVisible(true);
                        }
                        catch (Exception e) {
                            SLibUtilities.renderException(this, e);
                        }
                        finally {
                            setCursor(Cursor.getDefaultCursor());
                        }
                    }
                    else if (SLibUtilities.compareKeys(dps.getDpsTypeKey(), SDataConstantsSys.TRNU_TP_DPS_SAL_EST)) {
                        String textContact = "";
                        Vector<String> textsPrices = new Vector<>();
                        Vector<String> textsSalesPrices = new Vector<>();
                        Vector<String> textsSalesFreights = new Vector<>();
                        Vector<String> textsUnits = new Vector<>();

                        try {
                            setCursor(new Cursor(Cursor.WAIT_CURSOR)); 
                            
                            map = miClient.createReportParams();
                            map.put("nIdYear", dps.getPkYearId());
                            map.put("nIdDoc", dps.getPkDocId());
                            miClient.getSessionXXX().getCurrentCompany().getDbmsDataCompany().getDbmsBizPartnerBranches();
                            
                            for (int i = 0; i < company.getDbmsBizPartnerBranches().size(); i++ ) {
                                if (company.getDbmsBizPartnerBranches().get(i).getPkBizPartnerBranchId() == dps.getFkCompanyBranchId()) {
                                    comAddressTexts = company.getDbmsBizPartnerBranches().get(i).getDbmsBizPartnerBranchAddresses().get(0).obtainAddress(bprAddressFormat, SDataBizPartnerBranchAddress.ADDRESS_4ROWS, includeCountry);
                                    map.put("sAddressLine1", comAddressTexts[0] == null || comAddressTexts[0].isEmpty() ? "": comAddressTexts[0]);
                                    map.put("sAddressLine2", comAddressTexts[1] == null || comAddressTexts[1].isEmpty() ? "": comAddressTexts[1]);
                                    map.put("sAddressLine3", comAddressTexts[2].toUpperCase() == null || comAddressTexts[2].isEmpty() ? "": comAddressTexts[2].toUpperCase());
                                    map.put("sAddressLine4", comAddressTexts.length > 3 ? comAddressTexts[3] : "");
                                    map.put("sFiscalIdBp", miClient.getSessionXXX().getCurrentCompany().getDbmsDataCompany().getFiscalId());
                                    map.put("sTelephone", company.getDbmsBizPartnerBranches().get(i).getDbmsBizPartnerBranchContacts().get(0).getAuxTelephoneNumbers());
                                    break;
                                }
                            }

                            textsPrices.add("");
                            textsSalesPrices.add("");
                            textsSalesFreights.add("");

                            for (SDataDpsEntry entry : dps.getDbmsDpsEntries()) {
                                if (!entry.getIsDeleted()) {
                                    double price = entry.getOriginalPriceUnitaryCy();
                                    double salesPrice = entry.getSalesPriceUnitaryCy();
                                    double salesFreight = entry.getSalesFreightUnitaryCy();

                                    textsPrices.add(SLibUtilities.translateValueToText(price, miClient.getSessionXXX().getParamsErp().getDecimalsValue(),
                                    dps.getFkCurrencyId() == miClient.getSessionXXX().getParamsErp().getDbmsDataCurrency().getPkCurrencyId() ? SLibConstants.LAN_SPANISH :
                                    SLibConstants.LAN_ENGLISH, currency.getTextSingular(), currency.getTextPlural(), currency.getTextPrefix(), currency.getTextSuffix()));

                                    textsSalesPrices.add(SLibUtilities.translateValueToText(salesPrice, miClient.getSessionXXX().getParamsErp().getDecimalsValue(),
                                    dps.getFkCurrencyId() == miClient.getSessionXXX().getParamsErp().getDbmsDataCurrency().getPkCurrencyId() ? SLibConstants.LAN_SPANISH :
                                    SLibConstants.LAN_ENGLISH, currency.getTextSingular(), currency.getTextPlural(), currency.getTextPrefix(), currency.getTextSuffix()));

                                    textsSalesFreights.add(SLibUtilities.translateValueToText(salesFreight, miClient.getSessionXXX().getParamsErp().getDecimalsValue(),
                                    dps.getFkCurrencyId() == miClient.getSessionXXX().getParamsErp().getDbmsDataCurrency().getPkCurrencyId() ? SLibConstants.LAN_SPANISH :
                                    SLibConstants.LAN_ENGLISH, currency.getTextSingular(), currency.getTextPlural(), currency.getTextPrefix(), currency.getTextSuffix()));
                                }
                            }

                            map.put("oVectorTextPrice", textsPrices);
                            map.put("oVectorTextSalesPrice", textsSalesPrices);
                            map.put("oVectorTextSalesFreight", textsSalesFreights);

                            textsUnits.add("");

                            for (SDataDpsEntry entry : dps.getDbmsDpsEntries()) {
                                if (!entry.getIsDeleted()) {
                                    double quantity = 0;
                                    SDataUnit unit = null;
                                    quantity = entry.getOriginalQuantity();
                                    unit = (SDataUnit) SDataUtilities.readRegistry(miClient, SDataConstants.ITMU_UNIT, new int[] { entry.getFkOriginalUnitId() }, SLibConstants.EXEC_MODE_SILENT);
                                    
                                    textsUnits.add(SLibUtilities.translateUnitsToText(quantity, miClient.getSessionXXX().getParamsErp().getDecimalsQuantity(),
                                    dps.getFkCurrencyId() == miClient.getSessionXXX().getParamsErp().getDbmsDataCurrency().getPkCurrencyId() ? SLibConstants.LAN_SPANISH : SLibConstants.LAN_ENGLISH, 
                                    unit.getUnit(), unit.getUnit()));
                                }
                            }

                            map.put("oVectorTextUnit", textsUnits);

                            bprBranchContact = bprBranch.getDbmsBizPartnerBranchContact(new int[] { dps.getFkContactBizPartnerBranchId_n(), dps.getFkContactContactId_n() });
                            
                            if (bprBranchContact == null) {
                                for (int i = 0; i < bprBranch.getDbmsBizPartnerBranchContacts().size(); i++) {
                                    if (bprBranch.getDbmsBizPartnerBranchContacts().get(i).getFkContactTypeId() == SDataConstantsSys.BPSS_TP_CON_ADM && !bprBranch.getDbmsBizPartnerBranchContacts().get(i).getIsDeleted()) {
                                        textContact = bprBranch.getDbmsBizPartnerBranchContacts().get(i).getFirstname() +
                                                (bprBranch.getDbmsBizPartnerBranchContacts().get(i).getFirstname().length() > 0 ? " " : "") +
                                                bprBranch.getDbmsBizPartnerBranchContacts().get(i).getLastname();
                                    }

                                    if (!textContact.isEmpty()) {
                                        break;
                                    }
                                }
                            }
                            else {
                                textContact = bprBranchContact.getFirstname() + (bprBranchContact.getFirstname().length() > 0 ? " " : "") + bprBranchContact.getLastname();
                            }

                            map.put("sContact", textContact.isEmpty() ? bprBranch.getDbmsBizPartner() : textContact);
                            map.put("ctBpCus", SDataConstantsSys.BPSS_CT_BP_CUS);
                            map.put("ctBpSup", SDataConstantsSys.BPSS_CT_BP_SUP);
                            map.put("nFidCtBp", SLibUtilities.compareKeys(dps.getDpsTypeKey(), SDataConstantsSys.TRNU_TP_DPS_SAL_CON) ? SDataConstantsSys.BPSS_CT_BP_CUS : SDataConstantsSys.BPSS_CT_BP_SUP);
                            map.put("oDecimalFormat", miClient.getSessionXXX().getFormatters().getDecimalsValueUnitaryFormatFixed4());
                            map.put("oQuantityFormat", miClient.getSessionXXX().getFormatters().getDecimalsQuantityFormat());
                            map.put("oDateTextFormat", miClient.getSessionXXX().getFormatters().getDateTextFormat());
                            map.put("nFidTpCarBp", SModSysConsts.LOGS_TP_CAR_CAR);
                            map.put("nLogIncotermExw", SModSysConsts.LOGS_INC_EXW);
                            if (JOptionPane.showConfirmDialog(this, "Desea incluir una imagen en el reporte", "Cargar imagen", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                                map.put("imgItem", "" + getRouteImgReport());
                            }
                            
                            map.put("bPrintTon", contractKgAsTon);

                            jasperPrint = SDataUtilities.fillReport(miClient, SDataConstantsSys.REP_TRN_EST, map);
                            jasperViewer = new JasperViewer(jasperPrint, false);
                            jasperViewer.setTitle("Impresión de cotización");
                            jasperViewer.setVisible(true);
                        }
                        catch (Exception e) {
                            SLibUtilities.renderException(this, e);
                        }
                        finally {
                            setCursor(Cursor.getDefaultCursor());
                        }
                    }
                }
            }
        }
    }

    private void actionPrintContractMoves() {
        if (jbPrintContractMoves.isEnabled()) {
            if (isRowSelected()) {
                STrnUtilities.createReportContractAnalysis(miClient, (int[]) moTablePane.getSelectedTableRow().getPrimaryKey());
            }
        }
    }

    private void actionPrintOrderGoods() {
        if (jbPrintOrderGoods.isEnabled()) {
            if (isRowSelected()) {
                String sUserBuyer = "";
                String sUserAuthorize = "";
                String[] addressOficial = null;
                String[] addressDelivery = null;
                String[] addressDeliveryCompany = null;
                Cursor cursor = getCursor();
                Map<String, Object> map = null;
                JasperPrint jasperPrint = null;
                JasperViewer jasperViewer = null;
                SDataDps oDps = null;
                SDataBizPartnerBranch oCompanyBranch = null;
                SDataBizPartnerBranch oBizPartnerBranch = null;
                SDataBizPartnerBranchAddress oAddress = null;
                SDataUser oUserBuyer = null;
                SDataUser oUserAuthorize = null;
                
                oDps = (SDataDps) SDataUtilities.readRegistry(miClient, SDataConstants.TRN_DPS, moTablePane.getSelectedTableRow().getPrimaryKey(), SLibConstants.EXEC_MODE_SILENT);
                oCompanyBranch = (SDataBizPartnerBranch) SDataUtilities.readRegistry(miClient, SDataConstants.BPSU_BPB, new int[] { oDps.getFkCompanyBranchId() }, SLibConstants.EXEC_MODE_SILENT);
                oBizPartnerBranch = (SDataBizPartnerBranch) SDataUtilities.readRegistry(miClient, SDataConstants.BPSU_BPB, new int[] { oDps.getFkBizPartnerBranchId() }, SLibConstants.EXEC_MODE_SILENT);
                oAddress = (SDataBizPartnerBranchAddress) SDataUtilities.readRegistry(miClient, SDataConstants.BPSU_BPB_ADD, new int [] { oDps.getFkBizPartnerBranchId(),
                    oDps.getFkBizPartnerBranchAddressId() }, SLibConstants.EXEC_MODE_SILENT);

                addressOficial = oBizPartnerBranch.getDbmsBizPartnerBranchAddressOfficial().obtainAddress(miClient.getSessionXXX().getParamsErp().getFkLanguageId(),
                    SDataBizPartnerBranchAddress.ADDRESS_4ROWS, false);
                addressDelivery = oAddress.obtainAddress(miClient.getSessionXXX().getParamsErp().getFkLanguageId(),
                    SDataBizPartnerBranchAddress.ADDRESS_4ROWS, false);
                addressDeliveryCompany = oCompanyBranch.getDbmsBizPartnerBranchAddressOfficial().obtainAddress(miClient.getSessionXXX().getParamsErp().getFkLanguageId(),
                    SDataBizPartnerBranchAddress.ADDRESS_4ROWS, false);
                oUserBuyer = (SDataUser) SDataUtilities.readRegistry(miClient, SDataConstants.USRU_USR, new int[] { oDps.getFkUserNewId() }, SLibConstants.EXEC_MODE_SILENT);
                oUserAuthorize = (SDataUser) SDataUtilities.readRegistry(miClient, SDataConstants.USRU_USR, new int[] { oDps.getFkUserAuthorizedId() }, SLibConstants.EXEC_MODE_SILENT);

                sUserBuyer = SDataReadDescriptions.getCatalogueDescription(miClient, SDataConstants.USRU_USR, new int[] { oDps.getFkUserNewId() });
                sUserAuthorize = SDataReadDescriptions.getCatalogueDescription(miClient, SDataConstants.USRU_USR, new int[] { oDps.getFkUserAuthorizedId() });

                if ((oDps.getFkDpsCategoryId() == SDataConstantsSys.TRNU_TP_DPS_PUR_ORD[0] && oDps.getFkDpsClassId() == SDataConstantsSys.TRNU_TP_DPS_PUR_ORD[1] &&
                        oDps.getFkDpsTypeId() == SDataConstantsSys.TRNU_TP_DPS_PUR_ORD[2]) || oDps.getFkDpsCategoryId() == SDataConstantsSys.TRNU_TP_DPS_SAL_ORD[0] &&
                        oDps.getFkDpsClassId() == SDataConstantsSys.TRNU_TP_DPS_SAL_ORD[1] && oDps.getFkDpsTypeId() == SDataConstantsSys.TRNU_TP_DPS_SAL_ORD[2]) {
                    try {
                        setCursor(new Cursor(Cursor.WAIT_CURSOR));

                        map = miClient.createReportParams();
                        map.put("nIdYear", oDps.getPkYearId());
                        map.put("nIdDoc", oDps.getPkDocId());
                        map.put("sTitle", SDataReadDescriptions.getCatalogueDescription(miClient, SDataConstants.TRNU_TP_DPS, new int[] { oDps.getFkDpsCategoryId(),
                        oDps.getFkDpsClassId(), oDps.getFkDpsTypeId() }));
                        map.put("bIsSupplier", mbIsCatPurchase ? true : false);
                        map.put("sAddressLine1", addressOficial[0]);
                        map.put("sAddressLine2", addressOficial[1]);
                        map.put("sAddressLine3", addressOficial[2]);
                        map.put("sAddressLine4", addressOficial.length > 3 ? addressOficial[3] : "");
                        map.put("sAddressDelivery1", mbIsCatPurchase ? addressDeliveryCompany[0] : addressDelivery[0]);
                        map.put("sAddressDelivery2", mbIsCatPurchase ? addressDeliveryCompany[1] : addressDelivery[1]);
                        map.put("sAddressDelivery3", mbIsCatPurchase ? addressDeliveryCompany[2] : addressDelivery[2]);
                        map.put("sAddressDelivery4", mbIsCatPurchase ? addressDeliveryCompany.length > 3 ? addressDeliveryCompany[3] : "" :
                            addressDelivery.length > 3 ? addressDelivery[3] : "");
                        map.put("sUserBuyer", sUserBuyer != null ? sUserBuyer : oUserBuyer.getUser());
                        map.put("sUserAuthorize", sUserAuthorize != null ? sUserAuthorize : oUserAuthorize.getUser());
                        map.put("nBizPartnerCategory", mbIsCatPurchase ? SDataConstantsSys.BPSS_CT_BP_SUP : SDataConstantsSys.BPSS_CT_BP_CUS);
                        map.put("nIdTpCarSup", SModSysConsts.LOGS_TP_CAR_CAR);

                        jasperPrint = SDataUtilities.fillReport(miClient, SDataConstantsSys.REP_TRN_ORD_GDS, map);
                        jasperViewer = new JasperViewer(jasperPrint, false);
                        jasperViewer.setTitle("Impresión de orden de " + (mbIsCatPurchase ? "entrada" : "salida") + " de mercancias");
                        jasperViewer.setVisible(true);
                    }
                    catch (Exception e) {
                        SLibUtilities.renderException(this, e);
                    }
                    finally {
                        setCursor(cursor);
                    }
                }
            }
        }
    }

    private void actionPrintPhotoInvoice() {
        if (jbPrintPhotoInvoice.isEnabled()) {
            if (isRowSelected()) {
                String[] addressOficial = null;
                String[] addressDelivery = null;
                Cursor cursor = getCursor();
                Map<String, Object> map = null;
                JasperPrint jasperPrint = null;
                JasperViewer jasperViewer = null;
                SDataDps oDps = null;
                SDataBizPartnerBranch oCompanyBranch = null;
                SDataBizPartnerBranch oBizPartnerBranch = null;
                SDataBizPartnerBranchAddress oAddress = null;
                SDataCurrency oCurrency = null;

                oDps = (SDataDps) SDataUtilities.readRegistry(miClient, SDataConstants.TRN_DPS, moTablePane.getSelectedTableRow().getPrimaryKey(), SLibConstants.EXEC_MODE_SILENT);

                if (oDps.getDbmsDataCfd() != null) {
                    try {
                        SCfdUtils.printCfd(miClient, oDps.getDbmsDataCfd(), SLibConstants.UNDEFINED, SDataConstantsPrint.PRINT_MODE_VIEWER, 1, false);
                    }
                    catch (Exception e) {
                        SLibUtilities.renderException(this, e);
                    }
                }
                else {
                    oCompanyBranch = (SDataBizPartnerBranch) SDataUtilities.readRegistry(miClient, SDataConstants.BPSU_BPB, new int[] { oDps.getFkCompanyBranchId() }, SLibConstants.EXEC_MODE_SILENT);
                    oBizPartnerBranch = (SDataBizPartnerBranch) SDataUtilities.readRegistry(miClient, SDataConstants.BPSU_BPB, new int[] { oDps.getFkBizPartnerBranchId() }, SLibConstants.EXEC_MODE_SILENT);
                    oAddress = (SDataBizPartnerBranchAddress) SDataUtilities.readRegistry(miClient, SDataConstants.BPSU_BPB_ADD, new int [] { oDps.getFkBizPartnerBranchId(),
                        oDps.getFkBizPartnerBranchAddressId() }, SLibConstants.EXEC_MODE_SILENT);
                    oCurrency = (SDataCurrency) SDataUtilities.readRegistry(miClient, SDataConstants.CFGU_CUR, new int[] { oDps.getFkCurrencyId() }, SLibConstants.EXEC_MODE_SILENT);

                    addressOficial = oBizPartnerBranch.getDbmsBizPartnerBranchAddressOfficial().obtainAddress(miClient.getSessionXXX().getParamsErp().getFkLanguageId(),
                        SDataBizPartnerBranchAddress.ADDRESS_4ROWS, false);
                    addressDelivery = oAddress.obtainAddress(miClient.getSessionXXX().getParamsErp().getFkLanguageId(),
                        SDataBizPartnerBranchAddress.ADDRESS_4ROWS, false);

                    if (oDps.getFkDpsCategoryId() == SDataConstantsSys.TRNU_TP_DPS_SAL_INV[0] && oDps.getFkDpsClassId() == SDataConstantsSys.TRNU_TP_DPS_SAL_INV[1] &&
                            oDps.getFkDpsTypeId() == SDataConstantsSys.TRNU_TP_DPS_SAL_INV[2]) {
                        try {
                            setCursor(new Cursor(Cursor.WAIT_CURSOR));

                            map = miClient.createReportParams();
                            map.put("nIdYear", oDps.getPkYearId());
                            map.put("nIdDoc", oDps.getPkDocId());
                            map.put("sAddressLine1", addressOficial[0]);
                            map.put("sAddressLine2", addressOficial[1]);
                            map.put("sAddressLine3", addressOficial[2]);
                            map.put("sAddressLine4", addressOficial.length > 3 ? addressOficial[3] : "");
                            map.put("sAddressDelivery1", addressDelivery[0].compareTo(addressOficial[0]) == 0 ? "": addressDelivery[0]);
                            map.put("sAddressDelivery2", addressDelivery[1].compareTo(addressOficial[1]) == 0 ? "DOMICILIO DEL CLIENTE": addressDelivery[1]);
                            map.put("sAddressDelivery3", addressDelivery[2].compareTo(addressOficial[2]) == 0 ? "": addressDelivery[2]);
                            map.put("sAddressDelivery4", addressDelivery.length > 3 && addressOficial.length > 3 ?
                                addressDelivery[3].compareTo(addressOficial[3]) == 0 ? "": addressDelivery[3] : "");
                            map.put("nBizPartnerCategory", SDataConstantsSys.BPSS_CT_BP_CUS);
                            map.put("sValueText", SLibUtilities.translateValueToText(oDps.getTotalCy_r(), 2,
                                oDps.getFkCurrencyId() == miClient.getSessionXXX().getParamsErp().getDbmsDataCurrency().getPkCurrencyId() ? SLibConstants.LAN_SPANISH :
                                SLibConstants.LAN_ENGLISH, oCurrency.getTextSingular(), oCurrency.getTextPlural(), oCurrency.getTextPrefix(), oCurrency.getTextSuffix()));
                            map.put("sErpCurrencyKey", miClient.getSessionXXX().getParamsErp().getDbmsDataCurrency().getKey());
                            map.put("bShowBackground", true);

                            jasperPrint = SDataUtilities.fillReport(miClient, SDataConstantsSys.REP_TRN_DPS, map);
                            jasperViewer = new JasperViewer(jasperPrint, false);
                            jasperViewer.setTitle("Impresión de foto factura");
                            jasperViewer.setVisible(true);
                        }
                        catch (Exception e) {
                            SLibUtilities.renderException(this, e);
                        }
                        finally {
                            setCursor(cursor);
                        }
                    }
                }
            }
        }
    }
    
    private void actionShowCfdiXml() {
        if (jbShowCfdiXml.isEnabled()) {
            if (isRowSelected()) {
                try {
                    if (moDialogCfdRenderer == null) {
                        moDialogCfdRenderer = new SDialogCfdRenderer(miClient);
                    }
                    
                    SViewDps.showCfdiXml(miClient, (int[]) moTablePane.getSelectedTableRow().getPrimaryKey(), moDialogCfdRenderer);
                }
                catch (Exception e) {
                    SLibUtilities.renderException(this, e);
                }
            }
        }
    }

    private void actionGetCfdiXml() {
        if (jbGetCfdiXml.isEnabled()) {
            if (isRowSelected()) {
                try {
                    SViewDps.getCfdiXml(miClient, (int[]) moTablePane.getSelectedTableRow().getPrimaryKey());
                }
                catch (Exception e) {
                    SLibUtilities.renderException(this, e);
                }
            }
        }
    }
    
    private void actionShowDocPdf() {
        if (jbShowDocPdf.isEnabled()) {
            if (isRowSelected()) {
                try {
                    if (moDialogPdfViewer == null) {
                        moDialogPdfViewer = new SDialogPdfViewer((SGuiClient) miClient);
                    }
                    
                    SViewDps.showDocPdf(miClient, (int[]) moTablePane.getSelectedTableRow().getPrimaryKey(), moDialogPdfViewer);
                }
                catch (Exception e) {
                    SLibUtilities.renderException(this, e);
                }
            }
        }
    }
    
    private void actionGetDocPdf() {
        if (jbGetDocPdf.isEnabled()) {
            if (isRowSelected()) {
                try {
                    SViewDps.getDocPdf(miClient, (int[]) moTablePane.getSelectedTableRow().getPrimaryKey());
                }
                catch (Exception e) {
                    SLibUtilities.renderException(this, e);
                }
            }
        }
    }
    
    private void actionPrintAcknowledgmentCancellation() {
        if (jbPrintAcknowledgmentCancellation.isEnabled()) {
            if (isRowSelected()) {
                try {
                    SDataCfd cfd = SCfdUtils.getCfd(miClient, SDataConstantsSys.TRNS_TP_CFD_INV, (int[]) moTablePane.getSelectedTableRow().getPrimaryKey());
                    SCfdUtils.printCfdCancelAck(miClient, cfd, 0, SDataConstantsPrint.PRINT_MODE_VIEWER);
                }
                catch (Exception e) {
                    SLibUtilities.renderException(this, e);
                }
            }
        }
    }

    private void actionGetAcknowledgmentCancellation() {
        if (jbGetAcknowledgmentCancellation.isEnabled()) {
            if (isRowSelected()) {
                try {
                    SDataCfd cfd = SCfdUtils.getCfd(miClient, SDataConstantsSys.TRNS_TP_CFD_INV, (int[]) moTablePane.getSelectedTableRow().getPrimaryKey());
                    SCfdUtils.getAcknowledgmentCancellationCfd(miClient, cfd);
                }
                catch (Exception e) {
                    SLibUtilities.renderException(this, e);
                }
            }
        }
    }

    private void actionSignXml() throws Exception {
        if (jbSignXml.isEnabled()) {
           if (isRowSelected()) {
                boolean hasRightEmitCompForeignCurrency = miClient.getSessionXXX().getUser().hasRight(miClient, SDataConstantsSys.PRV_SAL_COMP_MON_EXT).HasRight;
                boolean hasRightEmitCompSignRestrict = miClient.getSessionXXX().getUser().hasRight(miClient, SDataConstantsSys.PRV_SAL_COMP_SIGN_RESTRICT).HasRight;
                boolean hasRightEmitCompSignImmex = miClient.getSessionXXX().getUser().hasRight(miClient, SDataConstantsSys.PRV_SAL_COMP_SIGN_IMMEX).HasRight;
                SDataDps dps = (SDataDps) SDataUtilities.readRegistry(miClient, SDataConstants.TRN_DPS, moTablePane.getSelectedTableRow().getPrimaryKey(), SLibConstants.EXEC_MODE_SILENT);
                SDataCustomerConfig customerConfig = (SDataCustomerConfig) SDataUtilities.readRegistry(miClient, SDataConstants.MKT_CFG_CUS, new int[] { dps.getFkBizPartnerId_r() } , SLibConstants.EXEC_MODE_SILENT);
                boolean isDpsForeignCurrency = !miClient.getSession().getSessionCustom().isLocalCurrency(new int[] { dps.getFkCurrencyId() });
                
                if (dps.getIsDeleted()) {
                    miClient.showMsgBoxWarning("El documento '" + dps.getDpsNumber() + "' está eliminado.");
                }
                else if (dps.getFkDpsStatusId() == SDataConstantsSys.TRNS_ST_DPS_ANNULED) {
                    miClient.showMsgBoxWarning("El documento '" + dps.getDpsNumber() + "' está anulado.");
                }
                else if (!SDataUtilities.isPeriodOpen(miClient, dps.getDate())) {
                    miClient.showMsgBoxWarning(SLibConstants.MSG_ERR_GUI_PER_CLOSE);
                }
                else if (dps.getDbmsDataCfd() == null) {
                    miClient.showMsgBoxWarning(SLibConstants.MSG_ERR_DB_REG_READ + "\nNo se encontró el archivo XML del documento '" + dps.getDpsNumber() + "'.");
                }
                else if (isDpsForeignCurrency && !hasRightEmitCompForeignCurrency && (customerConfig == null || !customerConfig.getIsSkipSignForeignCurrencyRestriction())) {
                    miClient.showMsgBoxWarning("El usuario '" + miClient.getSession().getUser().getName() + "' no puede emitir comprobantes en moneda extranjera.");
                }
                else if (customerConfig != null && customerConfig.getIsSignRestricted() && !hasRightEmitCompSignRestrict) {
                    miClient.showMsgBoxWarning("El usuario '" + miClient.getSession().getUser().getName() + "' no puede emitir comprobantes de clientes restringidos.");
                }
                else if (customerConfig != null && customerConfig.getIsSignImmex()&& !hasRightEmitCompSignImmex) {
                    miClient.showMsgBoxWarning("El usuario '" + miClient.getSession().getUser().getName() + "' no puede emitir comprobantes de clientes IMMEX.");
                }
                else {
                    switch(dps.getDbmsDataCfd().getFkXmlTypeId()) {
                        case SDataConstantsSys.TRNS_TP_XML_CFD:
                            if (dps.getDbmsDataCfd().getFkXmlStatusId() != SDataConstantsSys.TRNS_ST_DPS_EMITED) {
                                miClient.showMsgBoxWarning("El documento '" + dps.getDpsNumber() + "' debe estar emitido para volver a timbrarlo.");
                            }
                            else {
                                if (miClient.getSessionXXX().getParamsCompany().getDbmsDataCertificate_n() == null) {
                                    miClient.showMsgBoxWarning("No se ha configurado un certificado de sello digital (CSD).");
                                }
                                else if (miClient.getSessionXXX().getParamsCompany().getDbmsDataCertificate_n().getDate().compareTo(dps.getDate()) > 0) {
                                    miClient.showMsgBoxWarning("La vigencia del certificado de sello digital (CSD) actual es inválida para la fecha del documento '" + dps.getDpsNumber() + "' " +
                                            "(" + miClient.getSessionXXX().getFormatters().getDateFormat().format(dps.getDate()) + "):\n" +
                                            "La vigencia del certificado comienza el " + miClient.getSessionXXX().getFormatters().getDateFormat().format(miClient.getSessionXXX().getParamsCompany().getDbmsDataCertificate_n().getDate()) + ".");
                                }
                                else if (miClient.getSessionXXX().getParamsCompany().getDbmsDataCertificate_n().getExpirationDate().compareTo(dps.getDate()) < 0) {
                                    miClient.showMsgBoxWarning("La vigencia del certificado de sello digital (CSD) actual es inválida para la fecha del documento '" + dps.getDpsNumber() + "' " +
                                            "(" + miClient.getSessionXXX().getFormatters().getDateFormat().format(dps.getDate()) + "):\n" +
                                            "El certificado expiró el " + miClient.getSessionXXX().getFormatters().getDateFormat().format(miClient.getSessionXXX().getParamsCompany().getDbmsDataCertificate_n().getExpirationDate()) + ".");
                                }
                                else {
                                    if (miClient.showMsgBoxConfirm("¿Está seguro que desea volver a timbrar el documento '" + dps.getDpsNumber() + "'?") == JOptionPane.YES_OPTION) {
                                        try {
                                             SCfdUtils.computeCfdInvoice(miClient, dps, SDataConstantsSys.TRNS_TP_XML_CFD);
                                             miClient.getGuiModule(SDataConstants.MOD_SAL).refreshCatalogues(mnTabType);
                                             miClient.showMsgBoxInformation("El comprobante fiscal ha sido timbrado correctamente.");
                                        }
                                        catch (java.lang.Exception e) {
                                            throw new Exception("Ha ocurrido una excepción al timbrar o imprimir el comprobante fiscal: " + e);
                                        }
                                    }
                                }
                            }
                            break;
                        case SDataConstantsSys.TRNS_TP_XML_CFDI_32:
                        case SDataConstantsSys.TRNS_TP_XML_CFDI_33:
                        case SDataConstantsSys.TRNS_TP_XML_CFDI_40:
                            try {
                                if (((SClientInterface) miClient).getSessionXXX().getParamsCompany().getIsCfdiSendingAutomaticSal()) {
                                    if (SCfdUtils.signAndSendCfdi(miClient, dps.getDbmsDataCfd(), 0, true, true)) {
                                        miClient.getGuiModule(SDataConstants.MOD_SAL).refreshCatalogues(mnTabType);
                                    }
                                }
                                else {
                                    if (SCfdUtils.signCfdi(miClient, dps.getDbmsDataCfd(), 0)) {
                                        miClient.getGuiModule(SDataConstants.MOD_SAL).refreshCatalogues(mnTabType);
                                    }
                                }
                            }
                            catch (java.lang.Exception e) {
                                throw new Exception("Ha ocurrido una excepción al timbrar o imprimir el comprobante fiscal:\n" + e);
                            }
                            break;
                        default:
                            miClient.showMsgBoxWarning("No se puede timbrar el documento '" + dps.getDpsNumber() + "' porque su tipo es desconocido.");
                    }
                }
            }
        }
    }

    private void actionValidateCfdi() throws Exception {
        if (jbValidateCfdi.isEnabled()) {
           if (isRowSelected()) {
                SDataDps dps = (SDataDps) SDataUtilities.readRegistry(miClient, SDataConstants.TRN_DPS, moTablePane.getSelectedTableRow().getPrimaryKey(), SLibConstants.EXEC_MODE_SILENT);

                if (dps.getIsDeleted()) {
                    miClient.showMsgBoxWarning("El documento '" + dps.getDpsNumber() + "' está eliminado.");
                }
                else if (dps.getDbmsDataCfd() == null) {
                    miClient.showMsgBoxWarning(SLibConstants.MSG_ERR_DB_REG_READ + "\nNo se encontró el registro CFD del documento '" + dps.getDpsNumber() + "'.");
                }
                else {
                    Exception exception = null;
                    
                    try {
                        SGuiUtils.setCursorWait((SGuiClient) miClient);
                        
                        if (SCfdUtils.validateCfdi(miClient, dps.getDbmsDataCfd(), 0, true)) {
                            miClient.getGuiModule(SDataConstants.MOD_SAL).refreshCatalogues(mnTabType);
                        }
                    }
                    catch(Exception e) {
                        exception = e;
                    }
                    finally {
                        SGuiUtils.setCursorDefault((SGuiClient) miClient);
                    }
                    
                    if (exception != null) {
                        throw exception;
                    }
                }
            }
        }
    }
    
    private void actionGetCfdiStatus() throws Exception {
        if (jbGetCfdiStatus.isEnabled()) {
            if (isRowSelected()) {
                SDataDps dps = (SDataDps) SDataUtilities.readRegistry(miClient, SDataConstants.TRN_DPS, moTablePane.getSelectedTableRow().getPrimaryKey(), SLibConstants.EXEC_MODE_SILENT);

                if (dps.getIsDeleted()) {
                    miClient.showMsgBoxWarning("El documento '" + dps.getDpsNumber() + "' está eliminado.");
                }
                else if (dps.getDbmsDataCfd() == null) {
                    miClient.showMsgBoxWarning(SLibConstants.MSG_ERR_DB_REG_READ + "\nNo se encontró el registro CFD del documento '" + dps.getDpsNumber() + "'.");
                }
                else {
                    if (!dps.getDbmsDataCfd().isStamped()) {
                        miClient.showMsgBoxWarning("El documento '" + dps.getDpsNumber() + "' no está timbrado.");
                    }
                    else {
                        try {
                            miClient.getFrame().setCursor(new Cursor(Cursor.WAIT_CURSOR));
                            
                            SDataCfd cfd = dps.getDbmsDataCfd();
                            miClient.showMsgBoxInformation(new SCfdUtilsHandler(miClient).getCfdiSatStatus(cfd).getDetailedStatus());
                        }
                        catch (Exception e) {
                            SLibUtilities.renderException(this, e);
                        }
                        finally {
                            miClient.getFrame().setCursor(new Cursor(Cursor.DEFAULT_CURSOR));
                        }
                    }
                }
            }
        }
    }

    private void actionSendByEmail() {
        if (jbSendByEmail.isEnabled()) {
            if (isRowSelected()) {
                try {
                    switch (mnTabTypeAux02) {
                        case SDataConstantsSys.TRNX_TP_DPS_DOC:
                        case SDataConstantsSys.TRNX_TP_DPS_ADJ:
                            SDataCfd cfd = SCfdUtils.getCfd(miClient, SDataConstantsSys.TRNS_TP_CFD_INV, (int[]) moTablePane.getSelectedTableRow().getPrimaryKey());
                            SCfdUtils.sendCfd(miClient, cfd, 0, true);
                            break;
                            
                        case SDataConstantsSys.TRNX_TP_DPS_ORD:
                            boolean bReturnFile = false;
                            STrnUtilities.sendDpsOrder(miClient, (int[]) moTablePane.getSelectedTableRow().getPrimaryKey(), true, bReturnFile);
                            break;
                            
                        default:
                            // do nothing
                    }
                }
                catch (Exception e) {
                    SLibUtilities.renderException(this, e);
                }
            }
        }
    }

    private void actionExportDataToSwapServices() {
        if (jbExportDataToSwapServices != null && jbExportDataToSwapServices.isEnabled()) {
            SExportUtils.showProcessDialog(miClient.getFrame(),"Procesando...","Enviando datos a servicios SWAP...",() -> {
                    try {
                        miClient.getFrame().getRootPane().setCursor(new Cursor(Cursor.WAIT_CURSOR));
                        SResponses responses = SExportUtils.exportData(miClient.getSession(), SSyncType.PUR_ORDER, true, SExportUtils.EXPORT_MODE_CONFIRM);
                        SExportUtils.processResponses(miClient.getSession(), responses, mnModule, mnTabType);
                    }
                    catch (Exception e) {
                        SLibUtilities.printOutException(this, e);
                    }
                    finally {
                        miClient.getFrame().getRootPane().setCursor(new Cursor(Cursor.DEFAULT_CURSOR));
                    }
                }
            );
        }
    }
   
    private void actionRestoreCfdStamped() throws Exception {
        if (jbRestoreCfdStamped.isEnabled()) {
            if (isRowSelected()) {
                SDataDps dps = (SDataDps) SDataUtilities.readRegistry(miClient, SDataConstants.TRN_DPS, moTablePane.getSelectedTableRow().getPrimaryKey(), SLibConstants.EXEC_MODE_SILENT);

                if (dps.getIsDeleted()) {
                    miClient.showMsgBoxWarning("El documento '" + dps.getDpsNumber() + "' está eliminado.");
                }
                else {
                    boolean needUpdate = SCfdUtils.restoreCfdStamped(miClient, dps.getDbmsDataCfd(), 0, true);

                    if (needUpdate) {
                        miClient.getGuiModule(SDataConstants.MOD_SAL).refreshCatalogues(mnTabType);
                    }
                }
           }
        }
    }

    private void actionRestoreCfdCancelAck() throws Exception {
        if (jbRestoreCfdCancelAck.isEnabled()) {
           if (isRowSelected()) {
                SDataDps dps = (SDataDps) SDataUtilities.readRegistry(miClient, SDataConstants.TRN_DPS, moTablePane.getSelectedTableRow().getPrimaryKey(), SLibConstants.EXEC_MODE_SILENT);

                if (dps.getIsDeleted()) {
                    miClient.showMsgBoxWarning("El documento '" + dps.getDpsNumber() + "' está eliminado.");
                }
                else {
                    boolean needUpdate = SCfdUtils.restoreCfdCancelAckPdf(miClient, dps.getDbmsDataCfd(), 0, true);

                    if (needUpdate) {
                        miClient.getGuiModule(SDataConstants.MOD_SAL).refreshCatalogues(mnTabType);
                    }
                }
            }
        }
    }

    private void actionResetPacFlags() throws Exception {
        if (jbResetPacFlags.isEnabled()) {
           if (isRowSelected()) {
                SDataDps dps = (SDataDps) SDataUtilities.readRegistry(miClient, SDataConstants.TRN_DPS, moTablePane.getSelectedTableRow().getPrimaryKey(), SLibConstants.EXEC_MODE_SILENT);

                if (dps.getIsDeleted()) {
                    miClient.showMsgBoxWarning("El documento '" + dps.getDpsNumber() + "' está eliminado.");
                }
                else {
                    SCfdUtils.resetCfdiDeactivateFlags(miClient, dps.getDbmsDataCfd());
                    miClient.getGuiModule(SDataConstants.MOD_SAL).refreshCatalogues(mnTabType);
                }
           }
        }
    }
    
    private void actionAuthWebUpldSupportFiles() {
        try {
            if (jbAuthWebUpldSupportFiles.isEnabled()) {
                if (isRowSelected()) {
                    SGuiParams params = new SGuiParams();
                    params.setKey((int[]) moTablePane.getSelectedTableRow().getPrimaryKey());
                    ((SGuiClient) miClient).getSession().getModule(SModConsts.MOD_TRN_N).showForm(SModConsts.TRNX_SUP_FILE_DPS_PROC, SLibConstants.UNDEFINED, params);
                    miClient.getGuiModule(SDataConstants.MOD_PUR).refreshCatalogues(mnTabType);
                    miClient.getGuiModule(SDataConstants.MOD_PUR).refreshCatalogues(SDataConstants.TRNX_DPS_AUTH_APP);
                }
            }
        }
        catch (Exception e) {
            miClient.showMsgBoxWarning(e.getMessage());
        }
    }
    
    private void actionAuthWebDnldSupportFiles() {
        try {
            if (jbAuthWebDnldSupportFiles.isEnabled()) {
                if (isRowSelected()) {
                    SDbSupplierFileProcess fileProcess = new SDbSupplierFileProcess();
                    fileProcess.read(miClient.getSession(), (int[]) moTablePane.getSelectedTableRow().getPrimaryKey());
                    
                    if (fileProcess.getSuppFiles().isEmpty()) {
                        miClient.showMsgBoxWarning("La orden seleccionada no tiene archivos de soporte.");
                    }
                    else {
                        if (moAuthWebFileChooser == null) {
                            moAuthWebFileChooser = new JFileChooser();
                            moAuthWebFileChooser.setAcceptAllFileFilterUsed(false);
                            moAuthWebFileChooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
                            moAuthWebFileChooser.setDialogTitle("Seleccionar directorio para descargar archivos...");
                        }
                        
                        if (moAuthWebFileChooser.showSaveDialog(miClient.getFrame()) == JFileChooser.APPROVE_OPTION) {
                            
                            JDialog progressDialog = new JDialog(miClient.getFrame(), "Descargando...", true);
                            JProgressBar progressBar = new JProgressBar(0, 100);
                            progressBar.setStringPainted(true);

                            progressDialog.setLayout(new java.awt.BorderLayout());
                            progressDialog.add(new JLabel("Descargando archivo ZIP..."), java.awt.BorderLayout.NORTH);
                            progressDialog.add(progressBar, java.awt.BorderLayout.CENTER);

                            progressDialog.setSize(300, 100);
                            progressDialog.setLocationRelativeTo(miClient.getFrame());
                            
                            int files = 0;
                            
                            for (SDbSupplierFile file : fileProcess.getSuppFiles()) {
                                if (!file.getFilevaultId().isEmpty()) {
                                    boolean returnPath = false;
                                    SDocUtils.downloadFile(miClient.getSession(), SDocUtils.BUCKET_DOC_DPS_SUPPLIER, file.getFilevaultId(), moAuthWebFileChooser.getSelectedFile(), returnPath);
                                    files++;
                                }
                            }
                            
                            miClient.showMsgBoxInformation("Se " + (files == 1 ? "descargó 1 archivo" : "descargaron " + files + " archivos") + " de soporte de la orden seleccionada.");
                        }
                    }
                }
            }
        }
        catch (Exception e) {
            miClient.showMsgBoxWarning(e.getMessage());
        }
    }
    
    private void actionAuthWebDnldAllFiles() {
        try {
            if (!jbAuthWebDnldAllFiles.isEnabled() || !isRowSelected()) {
                return;
            }

            if (moAuthWebFileChooser == null) {
                moAuthWebFileChooser = new JFileChooser();
                moAuthWebFileChooser.setAcceptAllFileFilterUsed(false);
                moAuthWebFileChooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
                moAuthWebFileChooser.setDialogTitle("Seleccionar directorio para descargar archivos...");
            }

            if (moAuthWebFileChooser.showSaveDialog(miClient.getFrame()) != JFileChooser.APPROVE_OPTION) {
                return;
            }

            int[] pk = (int[]) moTablePane.getSelectedTableRow().getPrimaryKey();
            int year = pk[0];
            int doc = pk[1];
            ObjectMapper mapper = new ObjectMapper();
            JsonNode config = mapper.readTree(SCfgUtils.getParamValue(miClient.getSession().getStatement(), SDataConstantsSys.CFG_PARAM_SWAP_SERVICES_CONFIG));

            String baseUrl = SAuthJsonUtils.getValueOfElementAsText(config, SSwapConsts.CFG_OBJ_TXN_SRV, SSwapConsts.CFG_ATT_URL);
            String token = SAuthJsonUtils.getValueOfElementAsText(config, SSwapConsts.CFG_OBJ_TXN_SRV, SSwapConsts.CFG_ATT_TOKEN);
            String apiKey = SAuthJsonUtils.getValueOfElementAsText(config, SSwapConsts.CFG_OBJ_TXN_SRV, SSwapConsts.CFG_ATT_API_KEY);
            String url = baseUrl + "/api/documents/download-all-docs-zip/";

            ArrayNode documentArray = mapper.createArrayNode();
            ArrayNode ocArray = mapper.createArrayNode();
            int option;

            if (mbIsDocOrders) {
                String ocId = year + "_" + doc;
                ocArray.add(ocId);
                option = 0;
            }
            else {
                  String documentId = SExportUtils.getExtDataId(miClient, year, doc);

                if (documentId == null) {
                    throw new Exception("No se encontró información de este documento.");
                }

                documentArray.add(Integer.parseInt(documentId));
                option = 2;
            }

            ObjectNode jsonBody = mapper.createObjectNode();
            if (mbIsDocOrders) {
                jsonBody.set("oc_ids", ocArray);
            } 
            else if (mbIsDocInvoices) {
                jsonBody.set("document_ids", documentArray);
            }

            jsonBody.put("processing_type", option);
            String folio = SExportUtils.getDpsFolio(miClient, year, doc);
            if (folio == null || folio.isEmpty()) {
                folio = "DOC_" + year + "_" + doc;
            }

            String safeFolio = folio.replaceAll("[^a-zA-Z0-9_-]", "_");

            String filePath = moAuthWebFileChooser.getSelectedFile().getAbsolutePath()
                    + "\\" + safeFolio + ".zip";

            SwingWorker<Void, Void> worker = new SwingWorker<Void, Void>() {

                @Override
                protected Void doInBackground() throws Exception {
                    SExportUtils.requestSwapServiceToFile("", url, SHttpConsts.METHOD_POST, jsonBody.toString(), token, apiKey, filePath, SSwapConsts.TIME_180_SEC, progressBar);
                    return null;
                }

                @Override
                protected void done() {
                    progressDialog.dispose();
                    try {
                        get();
                        miClient.showMsgBoxInformation("Descarga completada correctamente.");
                    }
                    catch (Exception e) {
                        miClient.showMsgBoxWarning(e.getMessage());
                    }
                }
            };

            if (progressDialog == null) {
                initProgressDialog();
            }
            worker.execute();
            progressDialog.setVisible(true);
        }
        catch (Exception e) {
            miClient.showMsgBoxWarning(e.getMessage());
        }
    }
    
    // Actualizar fecha / uso CFDI de la orden de compra:
    
    private void actionAuthWebUpdateData () {
        if (jbAuthWebUpdateData.isEnabled()) {
            if (isRowSelected()) {
                if (moDialogUpdateDpsData == null) {
                    moDialogUpdateDpsData = new SDialogUpdateDpsData(miClient);
                }
                
                moDialogUpdateDpsData.formReset();
                moDialogUpdateDpsData.setValue(SDataConstants.TRN_DPS, moTablePane.getSelectedTableRow().getPrimaryKey());
                moDialogUpdateDpsData.setFormVisible(true);

                if (moDialogUpdateDpsData.getFormResult() == SLibConstants.FORM_RESULT_OK) {
                    miClient.getGuiModule(mnModule).refreshCatalogues(mnTabType);
                }
            }
        }
    }
    
    private void initProgressDialog() {
        progressDialog = new JDialog(miClient.getFrame(), "Descargando...", true);
        progressDialog.setSize(300, 100);
        progressDialog.setLocationRelativeTo(miClient.getFrame());
        progressDialog.setLayout(new BorderLayout());
        progressBar = new JProgressBar();
        progressBar.setIndeterminate(true);

        JLabel label = new JLabel("Descargando archivos, por favor espere...");
        label.setHorizontalAlignment(SwingConstants.CENTER);

        progressDialog.add(label, BorderLayout.NORTH);
        progressDialog.add(progressBar, BorderLayout.CENTER);
    }
    
    private void actionAuthWebClearSupportFiles() {
        try {
            if (jbAuthWebClearSupportFiles.isEnabled()) {
                if (isRowSelected()) {
                    SDbSupplierFileProcess fileProcess = new SDbSupplierFileProcess();
                    fileProcess.read(miClient.getSession(), (int[]) moTablePane.getSelectedTableRow().getPrimaryKey());
                    
                    if (fileProcess.getSuppFiles().isEmpty()) {
                        miClient.showMsgBoxWarning("La orden seleccionada no tiene archivos de soporte.");
                    }
                    else{
                        if (fileProcess.getDps().getFkDpsAuthorizationStatusId() == SDataConstantsSys.TRNS_ST_DPS_AUTHORN_NA ||
                                fileProcess.getDps().getFkDpsAuthorizationStatusId() == SDataConstantsSys.TRNS_ST_DPS_AUTHORN_REJECT) {
                            if (miClient.showMsgBoxConfirm("¿Está seguro que desea eliminar todos los archivos de soporte de la orden seleccionada?") == JOptionPane.YES_OPTION) {
                                int cant = fileProcess.getSuppFiles().size();
                                fileProcess.delete(miClient.getSession());

                                miClient.showMsgBoxInformation("Se eliminaron un total de " + cant + " archivos de soporte.");
                                miClient.getGuiModule(SDataConstants.MOD_PUR).refreshCatalogues(mnTabType);
                                miClient.getGuiModule(SDataConstants.MOD_PUR).refreshCatalogues(SDataConstants.TRNX_DPS_AUTH_APP);
                            }
                        }
                        else {
                            miClient.showMsgBoxWarning("No se pueden eliminar los archivos de soporte porque el estatus de autorización de la orden seleccionada es '" + fileProcess.getDpsStatus() + "'.");
                        }
                    }
                }
            }
        }
        catch (Exception e) {
            miClient.showMsgBoxWarning(e.getMessage());
        }
    }
    
    private void actionAuthWebStartAuth() {
        try {
            if (jbAuthWebStartAuth.isEnabled()) {
                if (isRowSelected()) {
                    /*
                    // start authorization request for obsolete web app (hosted in HostGator):
                    
                    if (SAuthorizationUtils.sendAuthornOrderAppWeb(miClient, (int[]) moTablePane.getSelectedTableRow().getPrimaryKey())) {
                        miClient.getGuiModule(SDataConstants.MOD_PUR).refreshCatalogues(mnTabType);
                        miClient.getGuiModule(SDataConstants.MOD_PUR).refreshCatalogues(SDataConstants.TRNX_DPS_AUTH_APP);
                    }
                    */
                    
                    // start authorization request for current web app (hosted in Google Cloud):
                    
                    SAuthzUtils.forceCheckAuthStatus(miClient.getSession(), SSwapConsts.RESOURCE_TYPE_PUR_ORDER, moTablePane.getSelectedTableRow().getPrimaryKey());
                    
                    if (SAuthorizationUtils.sendAuthornPurchaseOrderAppWeb(miClient, (int[]) moTablePane.getSelectedTableRow().getPrimaryKey())) {
                        miClient.getGuiModule(SDataConstants.MOD_PUR).refreshCatalogues(mnTabType);
                        miClient.getGuiModule(SDataConstants.MOD_PUR).refreshCatalogues(SDataConstants.TRNX_DPS_AUTH_APP);
                    }
                }
            }
        }
        catch (Exception e) {
            miClient.showMsgBoxWarning(e.getMessage());
        }
    }
    
    private void actionAuthWebAnnullAuth() {
        try {
            if (jbAuthWebAnnullAuth.isEnabled()) {
                if (isRowSelected()) {
                    SDbSupplierFileProcess fileProcess = new SDbSupplierFileProcess();
                    fileProcess.read(miClient.getSession(), (int[]) moTablePane.getSelectedTableRow().getPrimaryKey());
                    if (fileProcess.getDps().getFkDpsAuthorizationStatusId() != SDataConstantsSys.TRNS_ST_DPS_AUTHORN_NA
                            && fileProcess.getDps().getFkDpsAuthorizationStatusId() != SDataConstantsSys.TRNS_ST_DPS_AUTHORN_PENDING
                            && fileProcess.getDps().getFkDpsAuthorizationStatusId() != SDataConstantsSys.TRNS_ST_DPS_AUTHORN_REJECT) {
                        miClient.showMsgBoxInformation("No se puede anular la autorización porque el estatus de autorización de la orden seleccionada es '" + fileProcess.getDpsStatus() + "'.");
                    }
                    else {
                        boolean wasCancelled = false;
                        if (miClient.showMsgBoxConfirm("Se anulará el proceso de autorización de la orden seleccionada.\n" + SLibConstants.MSG_CNF_MSG_CONT) == JOptionPane.OK_OPTION) {
                            // Eliminar pasos de autorización:
                            if (!SAuthorizationUtils.hasStepsOfAuthorization(miClient.getSession(), SAuthorizationUtils.AUTH_TYPE_DPS, moTablePane.getSelectedTableRow().getPrimaryKey())) {
                                SServicesUtils.RejectData rejectData = SServicesUtils.askForRejectData(miClient.getSession());
                                String confirm;
                                if (rejectData != null) {
                                    SDataDps dps = (SDataDps) SDataUtilities.readRegistry(miClient, SDataConstants.TRN_DPS, moTablePane.getSelectedTableRow().getPrimaryKey(), SLibConstants.EXEC_MODE_SILENT);
                                    confirm = "Se anulará la autorización del pedido '" + dps.getNumberSeries() + "-" + dps.getNumber() + "',\n"
                                            + "por el usuario: " + rejectData.User + ",\n"
                                            + "con los siguientes comentarios:\n"
                                            + "\"" + rejectData.Notes + "\"\n"
                                            + SGuiConsts.MSG_CNF_CONT;

                                    if (miClient.showMsgBoxConfirm(confirm) == JOptionPane.YES_OPTION) {
                                        SDataRejectResource data = new SDataRejectResource();

                                        data.id_external_system = SSwapConsts.SIIE_EXT_SYS_ID;
                                        data.id_company = miClient.getSession().getConfigCompany().getCompanyId();
                                        data.id_resource_type = SSwapConsts.RESOURCE_TYPE_PUR_ORDER;
                                        data.siie_resource_id = "" + dps.getPkYearId() + "_" + dps.getPkDocId();
                                        data.id_actor_type = SExportDataAuthActor.ACTOR_TYPE_USER;
                                        data.external_user_id = rejectData.UserId;
                                        data.notes = rejectData.Notes;

                                        wasCancelled = SServicesUtils.requestCancelFlow(miClient.getSession(), SModConsts.TRN_DPS, data);

                                        miClient.showMsgBoxInformation("La autorización del pedido '" + dps.getNumberSeries() + "-" + dps.getNumber() + "' acaba de ser anulada.");
                                    }
                                }
                                else {
                                    miClient.showMsgBoxWarning("Los comentarios son obligatorios para la cancelación del flujo.");
                                    return;
                                }
                            }
                            else {
                                SAuthorizationUtils.deleteStepsOfAuthorization(miClient.getSession(), SAuthorizationUtils.AUTH_TYPE_DPS, fileProcess.getPrimaryKey());
                                wasCancelled = true;
                            }
                            
                            if (wasCancelled) {
                                // Eliminar archivos de la nube:
                                SDocUtils.deleteFilesToCloud(miClient.getSession(), fileProcess);

                                fileProcess.updateDpsStatus(miClient.getSession(), SDataConstantsSys.TRNS_ST_DPS_AUTHORN_NA);

                                // Actualizar estatus de autorización:
                                String sql = "UPDATE trn_dps_authorn SET b_del = 1 WHERE id_year = " + fileProcess.getPkYearId() + " AND id_doc = " + fileProcess.getPkDocId();
                                miClient.getSession().getStatement().execute(sql);
                            }

                            miClient.getGuiModule(SDataConstants.MOD_PUR).refreshCatalogues(mnTabType);
                            miClient.getGuiModule(SDataConstants.MOD_PUR).refreshCatalogues(SDataConstants.TRN_DPS);
                        }
                    }
                }
            }
        }
        catch (Exception e) {
            miClient.showMsgBoxWarning(e.getMessage());
        }
    }
    
    private void actionAuthWebViewAuthLog() {
        if (jbAuthWebViewAuthLog.isEnabled()) {
            if (! isRowSelected()) {
                miClient.showMsgBoxInformation(SGridConsts.MSG_SELECT_ROW);
            }
            else {
                if (SAuthorizationUtils.hasStepsOfAuthorization(miClient.getSession(), SAuthorizationUtils.AUTH_TYPE_DPS, moTablePane.getSelectedTableRow().getPrimaryKey())) {
                    SModuleUtilities.showSendsAuthAppWebLog(miClient, moTablePane.getSelectedTableRow());
                }
                else {
                    try {
                        int[] pk = (int[]) moTablePane.getSelectedTableRow().getPrimaryKey();
                        String sPk = pk[0] + "_" + pk[1];
                        SServicesUtils.AuthFlowStatus authFlowStatus = SServicesUtils.getAuthFlowStatus(miClient.getSession(), 
                                                                                    SSwapConsts.RESOURCE_TYPE_PUR_ORDER, 
                                                                                    sPk);
                        miClient.showMsgBoxInformation(authFlowStatus.toString());
                    }
                    catch (Exception e) {
                        SLibUtils.showException(this, e);
                    }                
                }
            }
        }
    }
    
    private void actionAuthWebViewAuthComments() {
        try {
            if (jbAuthWebViewAuthComments != null && jbAuthWebViewAuthComments.isEnabled()) {
                if (moDialogAuthComments == null) {
                    moDialogAuthComments = new SDialogDocumentAuthornComments((SGuiClient) miClient, "Comentarios de autorización en app web");
                }
                
                if (isRowSelected()) {
                    if (mbIsDocOrders) {
                        moDialogAuthComments.setValue(SModConsts.TRN_DPS, moTablePane.getSelectedTableRow().getPrimaryKey());
                    }
                    else if (mbIsDocInvoices) {
                        moDialogAuthComments.setValue(SSwapConsts.RESOURCE_TYPE_PUR_INVOICE, moTablePane.getSelectedTableRow().getPrimaryKey());
                    }
                    
                    moDialogAuthComments.setVisible(true);
                }
            }
        }
        catch (Exception e) {
            miClient.showMsgBoxWarning(e.getMessage());
        }
    }
    
    private void actionAuthWebForceCheckStatus() {
        if (jbAuthWebForceCheckStatus.isEnabled()) {
            if (! isRowSelected()) {
                miClient.showMsgBoxInformation(SGridConsts.MSG_SELECT_ROW);
            }
            else {
                String statusResponse = SAuthzUtils.forceCheckAuthStatus(miClient.getSession(), 
                                            SSwapConsts.RESOURCE_TYPE_PUR_ORDER, 
                                            moTablePane.getSelectedTableRow().getPrimaryKey());
                if (statusResponse != null && statusResponse.isEmpty()) {
                    miClient.showMsgBoxInformation("Estado de autorización verificado");
                    miClient.getGuiModule(SDataConstants.MOD_PUR).refreshCatalogues(mnTabType);
                    miClient.getGuiModule(SDataConstants.MOD_PUR).refreshCatalogues(SDataConstants.TRN_DPS);
                }
                else {
                    miClient.showMsgBoxWarning(statusResponse);
                }
            }
        }
    }
    
    public void publicActionPrint() {
        actionPrint(false);
    }
    
    @Override
    public void createSqlQuery() {
        String sqlWhere = "";
        String sqlSeries = "";
        STableSetting setting = null;

        for (int i = 0; i < mvTableSettings.size(); i++) {
            setting = (erp.lib.table.STableSetting) mvTableSettings.get(i);
            if (setting.getType() == STableConstants.SETTING_FILTER_DELETED && setting.getStatus() == STableConstants.STATUS_ON) {
                sqlWhere += (sqlWhere.length() == 0 ? "" : "AND ") + "d.b_del = 0 ";
            }
            else if (setting.getType() == STableConstants.SETTING_FILTER_PERIOD) {
                sqlWhere += (sqlWhere.length() == 0 ? "" : "AND ") + SDataSqlUtilities.composePeriodFilter((int[]) setting.getSetting(), "d.dt");
            }
            else if (setting.getType() == SFilterConstants.SETTING_FILTER_DOC_NAT) {
                if (((Integer) setting.getSetting()) != SLibConstants.UNDEFINED) {
                    sqlWhere += (sqlWhere.length() == 0 ? "" : "AND ") + "d.fid_dps_nat = " + ((Integer) setting.getSetting()) + " ";
                }
            }
            else if (setting.getType() == SFilterConstants.SETTING_FILTER_FUNC_AREA) {
                if (!((String) setting.getSetting()).isEmpty()) {
                    String funcAreas = ((String) setting.getSetting());
                    ArrayList<Integer> funcAreaIds = Stream.of(funcAreas.split(",")).map(String::trim).map(Integer::valueOf).collect(Collectors.toCollection(ArrayList::new));
                    ArrayList<Integer> funcSubAreaIds = null;
                    String sqlFuncSubAreaIds = "";
                    
                    try {
                        funcSubAreaIds = SDbFunctionalSubArea.getUserFunctionalSubAreaIds(miClient.getSession(), funcAreaIds);
                        sqlFuncSubAreaIds = funcSubAreaIds.stream().map(String::valueOf).collect(Collectors.joining(","));
                    }
                    catch (Exception e) {
                        SLibUtilities.renderException(this, e);
                    }
                    
                    sqlWhere += (sqlWhere.length() == 0 ? "" : "AND ") + "d.fid_func IN (" + funcAreas + ") " + (sqlFuncSubAreaIds.isEmpty() ? "" : "AND d.fid_func_sub IN (" + sqlFuncSubAreaIds + ") ");
                }
            }
        }
        
        boolean dnsRight = false; 
        
        if (mbIsDocOrders) {
            if (mbIsCatPurchase) {
                dnsRight = miClient.getSessionXXX().getUser().hasRight(miClient, SDataConstantsSys.PRV_PUR_DOC_ORD_ALL_DNS).HasRight;
            }
            else if (mbIsCatSales) {
                dnsRight = miClient.getSessionXXX().getUser().hasRight(miClient, SDataConstantsSys.PRV_SAL_DOC_ORD_ALL_DNS).HasRight;
            }
            
            if (!dnsRight) {
                ArrayList<SDataUserDnsDps> usrDnsDpss = miClient.getSessionXXX().getUser().getDbmsConfigurationTransaction().getUserDnsDps();
                if (!usrDnsDpss.isEmpty()) {
                    for (SDataUserDnsDps usrDnsDps : usrDnsDpss) {
                        sqlSeries += sqlSeries.isEmpty() ? "(" : "OR ";
                        sqlSeries += "d.num_ser = '" + usrDnsDps.getDocumentNumberSeries().getDocNumberSeries() + "' ";
                    }
                    sqlSeries += ") ";
                }
            }
        }
        
        msSql = "SELECT d.id_year, d.id_doc, d.dt, d.dt_doc_delivery_n, d.num_ref, d.comms_ref, d.exc_rate, " +
                "d.stot_r, d.tax_charged_r, d.tax_retained_r, d.tot_r, " +
                "d.stot_cur_r, d.tax_charged_cur_r, d.tax_retained_cur_r, d.tot_cur_r, " +
                "d.b_copy, d.b_link, d.b_close, d.b_audit, d.b_del, d.ts_link, d.ts_close, d.ts_new, d.ts_edit, d.ts_del, dt.code, " +
                "COALESCE(dc.pay_met, 'N/D') AS _pay_method, " +
                "COALESCE(dc.pay_way, 'N/D') AS _pay_way, " +
                (mbIsAuthWebPurchasing && mbIsDocOrders ? "IF(d.priority = " + SDataDps.PRIORITY_URGENT + ", " + STableConstants.ICON_VIEW_EXCL + ", 0) AS f_priority, " +
                "IF(fl.id_sup_file IS NOT NULL, " + STableConstants.ICON_VIEW_FOLDER + ", 0) AS f_files, " +
                "IF(COALESCE(sah.id_st_authorn, 0) > 1, " + STableConstants.ICON_VIEW_SALES + ", 0) AS f_send, " +
                "IF(fl.id_sup_file IS NOT NULL, CASE d.fid_st_dps_authorn " +
                "WHEN " + SDataConstantsSys.TRNS_ST_DPS_AUTHORN_AUTHORN + " THEN 'AUTORIZADO' " +
                "WHEN " + SDataConstantsSys.TRNS_ST_DPS_AUTHORN_REJECT + " THEN 'RECHAZADO' " +
                "ELSE sah.name END, sah.name) AS f_stat_auth, " +
                "IF(sah.id_st_authorn = " + SDataConstantsSys.CFGS_ST_AUTHORN_SND + ", " + STableConstants.ICON_VIEW_LIG_YEL + ", " +
                "IF(sah.id_st_authorn = " + SDataConstantsSys.CFGS_ST_AUTHORN_SNDF + ", " + STableConstants.ICON_VIEW_LIG_RED + ", " +
                STableConstants.ICON_NULL + ")) AS f_ico_send_warn, "
                : "");
        
        if (mbIsAuthWebPurchasing && mbIsDocOrders) {
            msSql += "IF ((SELECT COUNT(*) FROM " + SModConsts.TablesMap.get(SModConsts.CFGU_AUTHORN_STEP) + " AS stp WHERE "
                    + "     NOT stp.b_del AND stp.res_tab_name_n = '" + SModConsts.TablesMap.get(SModConsts.TRN_DPS) + "' "
                    + "     AND stp.fk_tp_authorn = " + SAuthorizationUtils.AUTH_TYPE_DPS + " "
                    + "        AND stp.res_pk_n1_n = d.id_year AND stp.res_pk_n2_n = d.id_doc) > 0,"
                    + "(IF(d.fid_st_dps_authorn = " + SDataConstantsSys.TRNS_ST_DPS_AUTHORN_REJECT + ", "
                    + "    COALESCE((SELECT GROUP_CONCAT(usr SEPARATOR ',') "
                    + "    FROM "
                    + "        cfgu_authorn_step AS steps1 "
                    + "        INNER JOIN erp.usru_usr AS u ON steps1.fk_usr_step = u.id_usr "
                    + "    WHERE "
                    + "        NOT steps1.b_del AND steps1.res_tab_name_n = '" + SModConsts.TablesMap.get(SModConsts.TRN_DPS) + "' "
                    + "        AND steps1.fk_tp_authorn = " + SAuthorizationUtils.AUTH_TYPE_DPS + " "
                    + "        AND steps1.res_pk_n1_n = d.id_year AND steps1.res_pk_n2_n = d.id_doc "
                    + "        AND NOT steps1.b_authorn AND steps1.b_reject AND steps1.lev = (SELECT step2.lev "
                    + "    FROM "
                    + "        cfgu_authorn_step AS step2 "
                    + "    WHERE "
                    + "        NOT step2.b_del AND step2.res_tab_name_n = '" + SModConsts.TablesMap.get(SModConsts.TRN_DPS) + "' "
                    + "        AND step2.fk_tp_authorn = " + SAuthorizationUtils.AUTH_TYPE_DPS + " "
                    + "        AND step2.res_pk_n1_n = d.id_year AND step2.res_pk_n2_n = d.id_doc "
                    + "        AND NOT step2.b_authorn AND step2.b_reject "
                    + "    ORDER BY step2.lev DESC "
                    + "    LIMIT 1)), "
                    + "    ''), "
                    + "    IF(d.fid_st_dps_authorn = " + SDataConstantsSys.TRNS_ST_DPS_AUTHORN_AUTHORN + ", "
                    + "    (SELECT usr FROM erp.usru_usr AS u WHERE u.id_usr = d.fid_usr_authorn), "
                    + "        COALESCE((SELECT GROUP_CONCAT(usr SEPARATOR ',') "
                    + "    FROM "
                    + "        cfgu_authorn_step AS steps1 "
                    + "        INNER JOIN erp.usru_usr AS u ON steps1.fk_usr_step = u.id_usr "
                    + "    WHERE "
                    + "        NOT steps1.b_del AND steps1.res_tab_name_n = '" + SModConsts.TablesMap.get(SModConsts.TRN_DPS) + "' "
                    + "        AND steps1.fk_tp_authorn = " + SAuthorizationUtils.AUTH_TYPE_DPS + " "
                    + "        AND steps1.res_pk_n1_n = d.id_year AND steps1.res_pk_n2_n = d.id_doc "
                    + "        AND NOT steps1.b_authorn AND NOT steps1.b_reject "
                    + "        AND steps1.lev = (SELECT step2.lev "
                    + "    FROM "
                    + "        cfgu_authorn_step AS step2 "
                    + "    WHERE "
                    + "        NOT step2.b_del AND step2.res_tab_name_n = '" + SModConsts.TablesMap.get(SModConsts.TRN_DPS) + "' "
                    + "        AND step2.fk_tp_authorn = " + SAuthorizationUtils.AUTH_TYPE_DPS + " "
                    + "        AND step2.res_pk_n1_n = d.id_year AND step2.res_pk_n2_n = d.id_doc "
                    + "        AND NOT step2.b_authorn AND NOT step2.b_reject "
                    + "    ORDER BY step2.lev ASC "
                    + "    LIMIT 1)), "
                    + "    '')))), "
                    + "COALESCE((SELECT  "
                    + "    ug.usr "
                    + "FROM "
                    + "    " + SModConsts.TablesMap.get(SModConsts.CFGU_AUTHORN_STEP) + " AS gstp "
                    + "        LEFT JOIN "
                    + "    " + SModConsts.TablesMap.get(SModConsts.USRU_USR) + " AS ug ON gstp.fk_usr_step = ug.id_usr "
                    + "WHERE "
                    + "    NOT gstp.b_del "
                    + "        AND gstp.res_tab_name_n = '" + SModConsts.TablesMap.get(SModConsts.TRN_DPS) + "' "
                    + "        AND gstp.fk_tp_authorn = " + SAuthorizationUtils.AUTH_TYPE_GOOGLE_DPS + " "
                    + "        AND gstp.res_pk_n1_n = d.id_year "
                    + "        AND gstp.res_pk_n2_n = d.id_doc "
                    + "LIMIT 1), 'N/D')) AS f_user_in_turn, ";
        }
        
        String sqlOrders = mbIsDocInvoices ? (
                "SELECT GROUP_CONCAT(DISTINCT CONCAT(ord.num_ser, IF(ord.num_ser = '', '', '-'), ord.num) ORDER BY ord.num_ser, ord.num SEPARATOR '; ' ) "
                + "FROM trn_dps_dps_supply AS dds "
                + "INNER JOIN trn_dps AS ord ON ord.id_year = dds.id_src_year AND ord.id_doc = dds.id_src_doc "
                + "WHERE NOT ord.b_del AND ord.fid_st_dps <> " + SDataConstantsSys.TRNS_ST_DPS_ANNULED + " AND dds.id_des_year = d.id_year AND dds.id_des_doc = d.id_doc") : "";
        
        msSql += "CONCAT(d.num_ser, IF(length(d.num_ser) = 0, '', '-'), d.num) AS f_num, " +
                "(SELECT f.code FROM cfgu_func AS f WHERE d.fid_func = f.id_func) AS f_func_code, " +
                "(SELECT fs.code FROM cfgu_func_sub AS fs WHERE d.fid_func_sub = fs.id_func_sub) AS f_func_sub_code, " +
                "(SELECT dn.code FROM erp.trnu_dps_nat AS dn WHERE d.fid_dps_nat = dn.id_dps_nat) AS f_dn_code, " +
                "(" + (!sqlOrders.isEmpty() ? sqlOrders : "''") + ") AS f_ord_num, " +
                "(SELECT de.concept FROM trn_dps_ety AS de WHERE de.id_doc = d.id_doc AND de.id_year = d.id_year AND NOT de.b_del ORDER BY de.id_ety LIMIT 1) AS f_concept, " +
                "(SELECT CONCAT(mo.id_year, '-', mo.num) FROM mfg_ord AS mo WHERE d.fid_mfg_year_n = mo.id_year AND d.fid_mfg_ord_n = mo.id_ord) AS f_mfg_ord, " +
                "IF(d.fid_st_dps = " + SDataConstantsSys.TRNS_ST_DPS_ANNULED + ", " + STableConstants.ICON_ST_ANNUL + ", " + STableConstants.ICON_NULL + ") AS f_ico, " +
                "IF((x.ts IS NULL OR doc_xml = '') AND p.doc_pdf_name IS NULL, " + STableConstants.ICON_NULL  + ", " + // not is CFD nor CFDI
                "IF((x.ts IS NULL OR doc_xml = '') AND p.doc_pdf_name IS NOT NULL, " + STableConstants.ICON_PDF + ", " + 
                "IF((x.fid_tp_xml = " + SDataConstantsSys.TRNS_TP_XML_CFD + " OR x.fid_tp_xml = " + SDataConstantsSys.TRNS_TP_XML_NA + ") AND p.doc_pdf_name IS NULL , " + STableConstants.ICON_XML + ", " + // is CFD
                "IF((x.fid_tp_xml = " + SDataConstantsSys.TRNS_TP_XML_CFD + " OR x.fid_tp_xml = " + SDataConstantsSys.TRNS_TP_XML_NA + ") AND p.doc_pdf_name IS NOT NULL , " + STableConstants.ICON_XML_PDF + ", " + // is CFD
                "IF(x.fid_st_xml = " + SDataConstantsSys.TRNS_ST_DPS_NEW + " OR LENGTH(uuid) = 0, " + STableConstants.ICON_XML_PEND + ", " + // CFDI pending sign
                "IF(LENGTH(xc.ack_can_xml) = 0 AND xc.ack_can_pdf_n IS NULL, " + STableConstants.ICON_XML_SIGN  + ", " + // CFDI signed, canceled only SIIE
                "IF(LENGTH(xc.ack_can_xml) != 0, " + STableConstants.ICON_XML_CANC_XML + ", " +  // CFDI canceled with cancellation acknowledgment in XML format
                "IF(xc.ack_can_pdf_n IS NOT NULL, " + STableConstants.ICON_XML_CANC_PDF + ", " + // CFDI canceled with cancellation acknowledgment in PDF format
                STableConstants.ICON_XML_SIGN + " " + // CFDI signed, canceled only SIIE
                ")))))))) AS f_ico_xml, " +
                "x.ts_prc, x.can_st, " + // cancellation status
                "bp.id_bp, bp.bp, bpc.bp_key, bpb.id_bpb, bpb.bpb, " +
                "(SELECT c.cur_key FROM erp.cfgu_cur AS c WHERE d.fid_cur = c.id_cur) AS f_cur_key, " +
                "'" + miClient.getSession().getSessionCustom().getLocalCurrencyCode() + "' AS f_cur_key_local, " +
                "(SELECT cob.code FROM erp.bpsu_bpb AS cob WHERE d.fid_cob = cob.id_bpb) AS f_cob_code, ul.usr, uc.usr, un.usr, ue.usr, ud.usr, " +
                "CASE d.fid_st_dps_authorn " +
                "WHEN " + SDataConstantsSys.TRNS_ST_DPS_AUTHORN_PENDING + " THEN " + STableConstants.ICON_ST_WAIT + " " +
                "WHEN " + SDataConstantsSys.TRNS_ST_DPS_AUTHORN_AUTHORN + " THEN " + STableConstants.ICON_VIEW_OK_GREEN + " " +
                "WHEN " + SDataConstantsSys.TRNS_ST_DPS_AUTHORN_REJECT + " THEN " + STableConstants.ICON_VIEW_REJECTED + " " +
                "ELSE " + STableConstants.ICON_NULL + " END AS f_status ";

        if (mbIsDocInvoices || mbIsDocCreditNotes) {
            if (mbSwapDataProcessing) {
                msSql += ", (SELECT CASE sdp.prc_type "
                        + "WHEN " + SDbSwapDataProcessing.PRC_TYPE_RAW_MAT_FREIGHT + " THEN '" + SDbSwapDataProcessing.ProcessingTypes.get(SDbSwapDataProcessing.PRC_TYPE_RAW_MAT_FREIGHT) + "' "
                        + "WHEN " + SDbSwapDataProcessing.PRC_TYPE_RAW_MAT_PURCHASE + " THEN '" + SDbSwapDataProcessing.ProcessingTypes.get(SDbSwapDataProcessing.PRC_TYPE_RAW_MAT_PURCHASE) + "' "
                        + "ELSE '" + SDbSwapDataProcessing.ProcessingTypes.get(SDbSwapDataProcessing.PRC_TYPE_STANDARD) + "' END "
                        + "FROM trn_swap_data_prc AS sdp WHERE sdp.fk_dps_year_n = d.id_year AND sdp.fk_dps_doc_n = d.id_doc AND NOT b_del LIMIT 1) AS f_prc_type ";
            }
            
            msSql += ", xu.usr, " +
                    "(SELECT rbkc.code FROM fin_bkc AS rbkc WHERE rbkc.id_bkc = r.id_bkc) AS f_rbkc_code, " +
                    "(SELECT rbpb.code FROM erp.bpsu_bpb AS rbpb WHERE rbpb.id_bpb = r.fid_cob) AS f_rbpb_code, " +
                    "CONCAT(r.id_year, '-', erp.lib_fix_int(r.id_per, 2)) as f_rper, " +
                    "CONCAT(r.id_tp_rec, '-', erp.lib_fix_int(r.id_num, " + SDataConstantsSys.NUM_LEN_FIN_REC + ")) as f_rnum ";
        }

        msSql +=
                "FROM trn_dps AS d " +
                "INNER JOIN erp.bpsu_bp AS bp ON d.fid_bp_r = bp.id_bp " +
                "INNER JOIN erp.bpsu_bp_ct AS bpc ON bp.id_bp = bpc.id_bp AND bpc.id_ct_bp = " + (mbIsCatPurchase ? SDataConstantsSys.BPSS_CT_BP_SUP : SDataConstantsSys.BPSS_CT_BP_CUS) + " " +
                "INNER JOIN erp.bpsu_bpb AS bpb ON d.fid_bpb = bpb.id_bpb " +
                "INNER JOIN erp.trnu_tp_dps AS dt ON d.fid_ct_dps = dt.id_ct_dps AND d.fid_cl_dps = dt.id_cl_dps AND d.fid_tp_dps = dt.id_tp_dps AND ";

        switch (mnTabTypeAux02) {
            case SDataConstantsSys.TRNX_TP_DPS_EST_EST:
            case SDataConstantsSys.TRNX_TP_DPS_EST_CON:
                msSql += (mbIsCatPurchase ?
                        "d.fid_ct_dps = " + SDataConstantsSys.TRNS_CL_DPS_PUR_EST[0] + " AND d.fid_cl_dps = " + SDataConstantsSys.TRNS_CL_DPS_PUR_EST[1] + " " :
                        "d.fid_ct_dps = " + SDataConstantsSys.TRNS_CL_DPS_SAL_EST[0] + " AND d.fid_cl_dps = " + SDataConstantsSys.TRNS_CL_DPS_SAL_EST[1] + " ");

                if (mnTabTypeAux02 == SDataConstantsSys.TRNX_TP_DPS_EST_EST) {
                    msSql += (mbIsCatPurchase ?
                            "AND d.fid_tp_dps = " + SDataConstantsSys.TRNU_TP_DPS_PUR_EST[2] + " " :
                            "AND d.fid_tp_dps = " + SDataConstantsSys.TRNU_TP_DPS_SAL_EST[2] + " ");
                }
                else if (mnTabTypeAux02 == SDataConstantsSys.TRNX_TP_DPS_EST_CON) {
                    msSql += (mbIsCatPurchase ?
                            "AND d.fid_tp_dps = " + SDataConstantsSys.TRNU_TP_DPS_PUR_CON[2] + " " :
                            "AND d.fid_tp_dps = " + SDataConstantsSys.TRNU_TP_DPS_SAL_CON[2] + " ");
                }
                break;

            case SDataConstantsSys.TRNX_TP_DPS_ORD:
                msSql += (mbIsCatPurchase ?
                        "d.fid_ct_dps = " + SDataConstantsSys.TRNS_CL_DPS_PUR_ORD[0] + " AND d.fid_cl_dps = " + SDataConstantsSys.TRNS_CL_DPS_PUR_ORD[1] + " " :
                        "d.fid_ct_dps = " + SDataConstantsSys.TRNS_CL_DPS_SAL_ORD[0] + " AND d.fid_cl_dps = " + SDataConstantsSys.TRNS_CL_DPS_SAL_ORD[1] + " ");
                break;

            case SDataConstantsSys.TRNX_TP_DPS_DOC:
                msSql += (mbIsCatPurchase ?
                        "d.fid_ct_dps = " + SDataConstantsSys.TRNS_CL_DPS_PUR_DOC[0] + " AND d.fid_cl_dps = " + SDataConstantsSys.TRNS_CL_DPS_PUR_DOC[1] + " " :
                        "d.fid_ct_dps = " + SDataConstantsSys.TRNS_CL_DPS_SAL_DOC[0] + " AND d.fid_cl_dps = " + SDataConstantsSys.TRNS_CL_DPS_SAL_DOC[1] + " ");
                break;

            case SDataConstantsSys.TRNX_TP_DPS_ADJ:
                msSql += (mbIsCatPurchase ?
                        "d.fid_ct_dps = " + SDataConstantsSys.TRNS_CL_DPS_PUR_ADJ[0] + " AND d.fid_cl_dps = " + SDataConstantsSys.TRNS_CL_DPS_PUR_ADJ[1] + " " :
                        "d.fid_ct_dps = " + SDataConstantsSys.TRNS_CL_DPS_SAL_ADJ[0] + " AND d.fid_cl_dps = " + SDataConstantsSys.TRNS_CL_DPS_SAL_ADJ[1] + " ");
                break;
                
            default:
        }

        String complementaryDbName = "";
        
        try {
            complementaryDbName = SClientUtils.getComplementaryDdName((SClientInterface) miClient);
        }
        catch (Exception e) {
            SLibUtils.printException(this, e);
        }
            
        msSql +=
                "INNER JOIN erp.usru_usr AS ul ON d.fid_usr_link = ul.id_usr " +
                "INNER JOIN erp.usru_usr AS uc ON d.fid_usr_close = uc.id_usr " +
                "INNER JOIN erp.usru_usr AS un ON d.fid_usr_new = un.id_usr " + (mbHasRightAuthor ? " AND d.fid_usr_new = " + miClient.getSession().getUser().getPkUserId() + " " : "") +
                "INNER JOIN erp.usru_usr AS ue ON d.fid_usr_edit = ue.id_usr " +
                "INNER JOIN erp.usru_usr AS ud ON d.fid_usr_del = ud.id_usr " +
                (mbIsAuthWebPurchasing && mbIsDocOrders ? "LEFT OUTER JOIN trn_sup_file_dps AS fl ON d.id_year = fl.id_year AND d.id_doc = fl.id_doc " +
                "LEFT OUTER JOIN trn_dps_authorn AS ah ON d.id_year = ah.id_year AND d.id_doc = ah.id_doc AND NOT ah.b_del " +
                "LEFT OUTER JOIN erp.cfgs_st_authorn AS sah ON ah.fid_st_authorn = sah.id_st_authorn " : "") +
                "LEFT OUTER JOIN trn_cfd AS x ON d.id_year = x.fid_dps_year_n AND d.id_doc = x.fid_dps_doc_n " +
                "LEFT OUTER JOIN trn_dps_cfd AS dc ON d.id_year = dc.id_year AND d.id_doc = dc.id_doc " +
                "LEFT OUTER JOIN " + complementaryDbName + ".trn_cfd AS xc ON x.id_cfd = xc.id_cfd " +
                "LEFT OUTER JOIN " + complementaryDbName + ".trn_pdf AS p ON d.id_year = p.id_year AND d.id_doc = p.id_doc " +
                "LEFT OUTER JOIN erp.usru_usr AS xu ON x.fid_usr_prc = xu.id_usr ";
        
        if (mbIsDocInvoices || mbIsDocCreditNotes) {
            msSql +=
                    "LEFT OUTER JOIN trn_dps_rec AS dr ON d.id_year = dr.id_dps_year AND d.id_doc = dr.id_dps_doc " +
                    "LEFT OUTER JOIN fin_rec AS r ON dr.fid_rec_year = r.id_year AND dr.fid_rec_per = r.id_per AND dr.fid_rec_bkc = r.id_bkc AND dr.fid_rec_tp_rec = r.id_tp_rec AND dr.fid_rec_num = r.id_num ";
        }

        msSql += (sqlWhere.length() == 0 ? "" : "WHERE " + sqlWhere);
        
        msSql += (sqlSeries.isEmpty() ? "" : (sqlWhere.isEmpty() ? "WHERE " : "AND ") + sqlSeries);

        if (mbIsAuthWebPurchasing && mbIsDocOrders) {
            msSql += "GROUP BY dt.code, d.num_ser, CAST(d.num AS UNSIGNED INTEGER), d.num, d.dt, bp.bp, bpc.bp_key, bp.id_bp, bpb.bpb, bpb.id_bpb ";
        }
        
        if (getDpsSortingType() == SDataConstantsSys.CFGS_TP_SORT_BIZ_P_DOC) {
            msSql += "ORDER BY ";

            if ((mbIsCatPurchase && miClient.getSessionXXX().getParamsErp().getFkSortingSupplierTypeId() == SDataConstantsSys.CFGS_TP_SORT_KEY_NAME) ||
                (mbIsCatSales && miClient.getSessionXXX().getParamsErp().getFkSortingCustomerTypeId() == SDataConstantsSys.CFGS_TP_SORT_KEY_NAME)) {
                msSql += "bpc.bp_key, bp.bp, ";
            }
            else {
                msSql += "bp.bp, bpc.bp_key, ";
            }

            msSql += "bp.id_bp, bpb.bpb, bpb.id_bpb, dt.code, d.num_ser, CAST(d.num AS UNSIGNED INTEGER), d.num, d.dt ";
        }
        else {
            msSql += "ORDER BY dt.code, d.num_ser, CAST(d.num AS UNSIGNED INTEGER), d.num, d.dt, ";

            if ((mbIsCatPurchase && miClient.getSessionXXX().getParamsErp().getFkSortingSupplierTypeId() == SDataConstantsSys.CFGS_TP_SORT_KEY_NAME) ||
                (mbIsCatSales && miClient.getSessionXXX().getParamsErp().getFkSortingCustomerTypeId() == SDataConstantsSys.CFGS_TP_SORT_KEY_NAME)) {
                msSql += "bpc.bp_key, bp.bp, ";
            }
            else {
                msSql += "bp.bp, bpc.bp_key, ";
            }

            msSql += "bp.id_bp, bpb.bpb, bpb.id_bpb ";
        }
        
        if (mnTabTypeAux02 == SDataConstantsSys.TRNX_TP_DPS_ORD) {
            erp.lib.gui.SGuiDate oGuiDate = (erp.lib.gui.SGuiDate) moTabFilterDatePeriod.getDate();
            boolean isByYear = oGuiDate.getDataType() == SLibConstants.GUI_DATE_AS_YEAR;
            SAuthDBUtils.refreshAuthMsAuthData(miClient.getSession(), msSql, isByYear);
        }
    }

    @Override
    public void actionPerformed(java.awt.event.ActionEvent evt) {
        super.actionPerformed(evt);

        try {
            if (evt.getSource() instanceof javax.swing.JButton) {
                JButton button = (JButton) evt.getSource();

                if (button == jbAnnul) {
                    actionAnnul();
                }
                else if (button == jbCopy) {
                    actionCopy();
                }
                else if (button == jbImport) {
                    actionImport();
                }
                else if (button == jbImportCfdiWithOutDps){
                    actionImportCfdi(false);
                }
                else if (button == jbImportCfdiWithDps){
                    actionImportCfdi(true);
                }
                else if (button == jbImportMatRequest){
                    actionImportMaterialRequest();
                }
                else if (button == jbChangeDpsEntryItem) {
                    actionChangeDpsEntryItem();
                }
                else if (button == jbChangeDeliveryAddress) {
                    actionChangeDeliveryAddress();
                }
                else if (button == jbChangeAgentSupervisor) {
                    actionChangeAgentSupervisor();
                }
                else if (button == jbSetDeliveryDate) {
                    actionSetDeliveryDate();
                }
                else if (button == jbChangeDpsDate) {
                    actionChangeDpsDate();
                }
                else if (button == jbSetReferenceCommissions) {
                    actionSetReferenceCommissions();
                }
                else if (button == jbViewNotes) {
                    actionViewNotes();
                }
                else if (button == jbViewLinks) {
                    actionViewLinks();
                }
                else if (button == jbViewContractAnalysis) {
                    actionViewContractAnalysis();
                }
                else if (button == jbRevertLinks) {
                    actionRevertLinks();
                }
                else if (button == jbViewAccountingRecord) {
                    actionViewAccountingRecord();
                }
                else if (button == jbViewAccountingDetailsDps) {
                    actionViewAccountingDetailsDps();
                }
                else if (button == jbViewAccountingDetailsBizPartner) {
                    actionViewAccountingDetailsBizPartner();
                }
                else if (button == jbPrint) {
                    actionPrint(false);
                }
                else if (button == jbPrintEnglish) {
                    actionPrintEnglish(false);
                }
                else if (button == jbPrintByRange) {
                    actionPrintByRange();
                }
                else if (button == jbPrintContractKgAsTon) {
                    actionPrint(true);
                }
                else if (button == jbPrintContractMoves) {
                    actionPrintContractMoves();
                }
                else if (button == jbPrintOrderGoods) {
                    actionPrintOrderGoods();
                }
                else if (button == jbPrintPhotoInvoice) {
                    actionPrintPhotoInvoice();
                }
                else if (button == jbShowCfdiXml) {
                    actionShowCfdiXml();
                }
                else if (button == jbGetCfdiXml) {
                    actionGetCfdiXml();
                }
                else if (button == jbShowDocPdf) {
                    actionShowDocPdf();
                }
                else if (button == jbGetDocPdf) {
                    actionGetDocPdf();
                }
                else if (button == jbPrintAcknowledgmentCancellation) {
                    actionPrintAcknowledgmentCancellation();
                }
                else if (button == jbGetAcknowledgmentCancellation) {
                    actionGetAcknowledgmentCancellation();
                }
                else if (button == jbSignXml) {
                    actionSignXml();
                }
                else if (button == jbValidateCfdi) {
                    actionValidateCfdi();
                }
                else if (button == jbGetCfdiStatus) {
                    actionGetCfdiStatus();
                }
                else if (button == jbSendByEmail) {
                    actionSendByEmail();
                }
                else if (button == jbExportDataToSwapServices) {
                    actionExportDataToSwapServices();
                }
                else if (button == jbRestoreCfdStamped) {
                    actionRestoreCfdStamped();
                }
                else if (button == jbRestoreCfdCancelAck) {
                    actionRestoreCfdCancelAck();
                }
                else if (button == jbResetPacFlags) {
                    actionResetPacFlags();
                }
                else if (button == jbAuthWebUpldSupportFiles) {
                    actionAuthWebUpldSupportFiles();
                }
                else if (button == jbAuthWebStartAuth) {
                    actionAuthWebStartAuth();
                }
                else if (button == jbAuthWebViewAuthLog) {
                    actionAuthWebViewAuthLog();
                }
                else if (button == jbAuthWebDnldSupportFiles) {
                    actionAuthWebDnldSupportFiles();
                }
                else if (button == jbAuthWebClearSupportFiles) {
                    actionAuthWebClearSupportFiles();
                }
                else if (button == jbAuthWebAnnullAuth) {
                    actionAuthWebAnnullAuth();
                }
                else if (button == jbAuthWebForceCheckStatus) {
                    actionAuthWebForceCheckStatus();
                }
                else if (button == jbAuthWebViewAuthComments) {
                    actionAuthWebViewAuthComments();
                }
                else if (button == jbAuthWebDnldAllFiles) {
                    actionAuthWebDnldAllFiles();
                }
                else if (button == jbAuthWebUpdateData) {
                    actionAuthWebUpdateData();
                }
            }
        }
        catch (Exception e) {
            SLibUtilities.renderException(this, e);
        }
        finally {
            miClient.getFrame().setCursor(new Cursor(Cursor.DEFAULT_CURSOR));
        }
    }
    
    /**
     * Retrieve and show CFDI's XML.
     * @param client GUI client.
     * @param dpsKey Document's primary key.
     * @param renderer CFD renderer.
     * @throws Exception 
     */
    public static void showCfdiXml(final SClientInterface client, final int[] dpsKey, final SDialogCfdRenderer renderer) throws Exception {
        SDataCfd cfd = SCfdUtils.getCfd(client, SDataConstantsSys.TRNS_TP_CFD_INV, dpsKey);

        if (cfd == null || cfd.getDocXml().isEmpty() || cfd.getDocXmlName().isEmpty()) {
            throw new FileNotFoundException(SLibConstants.MSG_ERR_DB_REG_READ + "\nNo se encontró el archivo XML del documento.");
        }
        else {
            renderer.renderCfdXml(cfd.getDocXml(), cfd.getDocXmlName());
        }
    }
    
    /**
     * Retrieve and allow to save CFDI's XML.
     * @param client GUI client.
     * @param dpsKey Document's primary key.
     * @throws Exception 
     */
    public static void getCfdiXml(final SClientInterface client, final int[] dpsKey) throws Exception {
        SDataCfd cfd = SCfdUtils.getCfd(client, SDataConstantsSys.TRNS_TP_CFD_INV, dpsKey);
        SCfdUtils.downloadXmlCfd(client, cfd);
    }
    
    /**
     * Retrive and show document's PDF.
     * @param client GUI client.
     * @param dpsKey Document's primary key.
     * @param viewer PDF viewer.
     * @throws Exception 
     */
    public static void showDocPdf(final SClientInterface client, final int[] dpsKey, final SDialogPdfViewer viewer) throws Exception {
        SDataPdf pdf = (SDataPdf) SDataUtilities.readRegistry(client, SDataConstants.TRN_PDF, dpsKey, SLibConstants.EXEC_MODE_SILENT);
        File file = pdf == null ? null : pdf.downloadPdfFile(client, SDataPdf.MODE_TEMP_DIR);

        if (file != null && file.exists()) {
            String folio = SThinDps.readDpsNumber(dpsKey, client.getSession().getStatement());
            String issuer = SThinDps.readDpsBizPartner(dpsKey, client.getSession().getStatement());

            SDocument document = new SDocument() {
                
                @Override
                public String getFolio() {
                    return folio;
                }

                @Override
                public String getIssuer() {
                    return issuer;
                }

                @Override
                public String getFileName() {
                    return pdf.getDocPdfName();
                }
            };

            viewer.setPdf(document, file);
            viewer.setVisible(true);
        }
        else {
            client.showMsgBoxWarning("El documento no tiene archivo PDF.");
        }
    }
    
    /**
     * Retrive and allow to save document's PDF.
     * This method is barely needed, but declared for consistence with rest of show/get methods.
     * @param client GUI client.
     * @param dpsKey Document's primary key.
     * @throws Exception 
     */
    public static void getDocPdf(final SClientInterface client, final int[] dpsKey) throws Exception {
        SCfdUtils.downloadXmlPdf(client, dpsKey);
    }
}
