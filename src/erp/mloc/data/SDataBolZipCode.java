/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package erp.mloc.data;

import erp.client.SClientInterface;
import erp.data.SDataConstants;
import erp.lib.SLibConstants;
import erp.lib.SLibUtilities;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Date;

/**
 *
 * @author Isabel Servín, Sergio Flores
 */
public class SDataBolZipCode extends erp.lib.data.SDataRegistry implements java.io.Serializable{
    
    public static final String DUMMY = "00000";

    protected String msPkZipCode;
    protected String msPkStateCode;
    protected String msCountyCode;
    protected String msLocalityCode;
    protected Double mdCentroidLatitude_n;
    protected Double mdCentroidLongitude_n;
    protected Double mdInternalPointLatitude_n;
    protected Double mdInternalPointLongitude_n;
    protected boolean mbDeleted;
    protected int mnFkUserId;
    protected Date mtTsUser;

    protected SDataBolCounty moDbmsBolCounty;
    protected SDataBolLocality moDbmsBolLocality;

    public SDataBolZipCode() {
        super(SDataConstants.LOCS_BOL_ZIP_CODE);
        reset();
    }
    
    public void setPkZipCode(String s) { msPkZipCode = s; }
    public void setPkStateCode(String s) { msPkStateCode = s; }
    public void setCountyCode(String s) { msCountyCode = s; }
    public void setLocalityCode(String s) { msLocalityCode = s; }
    public void setCentroidLatitude_n(Double d) { mdCentroidLatitude_n = d; }
    public void setCentroidLongitude_n(Double d) { mdCentroidLongitude_n = d; }
    public void setInternalPointLatitude_n(Double d) { mdInternalPointLatitude_n = d; }
    public void setInternalPointLongitude_n(Double d) { mdInternalPointLongitude_n = d; }
    public void setDeleted(boolean b) { mbDeleted = b; }
    public void setFkUserId(int n) { mnFkUserId = n; }
    public void setTsUser(Date t) { mtTsUser = t; }

    public String getPkZipCode() { return msPkZipCode; }
    public String getPkStateCode() { return msPkStateCode; }
    public String getCountyCode() { return msCountyCode; }
    public String getLocalityCode() { return msLocalityCode; }
    public Double getCentroidLatitude_n() { return mdCentroidLatitude_n; }
    public Double getCentroidLongitude_n() { return mdCentroidLongitude_n; }
    public Double getInternalPointLatitude_n() { return mdInternalPointLatitude_n; }
    public Double getInternalPointLongitude_n() { return mdInternalPointLongitude_n; }
    public boolean isDeleted() { return mbDeleted; }
    public int getFkUserId() { return mnFkUserId; }
    public Date getTsUser() { return mtTsUser; }

    public void setDbmsBolCounty(SDataBolCounty o) { moDbmsBolCounty = o; }
    public void setDbmsBolLocality(SDataBolLocality o) { moDbmsBolLocality = o; }
    
    public SDataBolCounty getDbmsBolCounty() { return moDbmsBolCounty; }
    public SDataBolLocality getDbmsBolLocality() { return moDbmsBolLocality; }

    @Override
    public void setPrimaryKey(Object pk) {
        msPkZipCode = ((String[]) pk)[0];
        msPkStateCode = ((String[]) pk)[1];
    }

    @Override
    public Object getPrimaryKey() {
        return new String[] { msPkZipCode, msPkStateCode };
    }

    @Override
    public void reset() {
        super.resetRegistry();
        
        msPkZipCode = "";
        msPkStateCode = "";
        msCountyCode = "";
        msLocalityCode = "";
        mdCentroidLatitude_n = null;
        mdCentroidLongitude_n = null;
        mdInternalPointLatitude_n = null;
        mdInternalPointLongitude_n = null;
        mbDeleted = false;
        mnFkUserId = 0;
        mtTsUser = null;

        moDbmsBolCounty = null;
        moDbmsBolLocality = null;
    }

    @Override
    public int read(Object pk, Statement statement) {
        String[] key = (String[]) pk;
        String sql;
        ResultSet resultSet;

        mnLastDbActionResult = SLibConstants.UNDEFINED;
        reset();

        try {
            sql = "SELECT * FROM erp.locs_bol_zip_code WHERE id_zip_code = '" + key[0] + ( key.length > 1 ? "' AND id_sta_code = '" + key[1] + "'" : "'");
            resultSet = statement.executeQuery(sql);
            if (!resultSet.next()) {
                throw new Exception(SLibConstants.MSG_ERR_REG_FOUND_NOT);
            }
            else {
                msPkZipCode = resultSet.getString("id_zip_code");
                msPkStateCode = resultSet.getString("id_sta_code");
                msCountyCode = resultSet.getString("county_code");
                msLocalityCode = resultSet.getString("locality_code");
                mdCentroidLatitude_n = resultSet.getDouble("centroid_lat_n");
                if (resultSet.wasNull()) {
                    mdCentroidLatitude_n = null;
                }
                mdCentroidLongitude_n = resultSet.getDouble("centroid_lon_n");
                if (resultSet.wasNull()) {
                    mdCentroidLongitude_n = null;
                }
                mdInternalPointLatitude_n = resultSet.getDouble("int_point_lat_n");
                if (resultSet.wasNull()) {
                    mdInternalPointLatitude_n = null;
                }
                mdInternalPointLongitude_n = resultSet.getDouble("int_point_lon_n");
                if (resultSet.wasNull()) {
                    mdInternalPointLongitude_n = null;
                }
                mbDeleted = resultSet.getBoolean("b_del");
                mnFkUserId = resultSet.getInt("fid_usr");
                mtTsUser = resultSet.getTimestamp("ts_usr");

                mbIsRegistryNew = false;
                mnLastDbActionResult = SLibConstants.DB_ACTION_READ_OK;
            }
            
            // Read county:
            
            if (!msCountyCode.isEmpty()) {
                moDbmsBolCounty = new SDataBolCounty();
                moDbmsBolCounty.read(new String[] { msCountyCode, msPkStateCode }, statement);
            }
            
            // Read locality
            
            if (!msLocalityCode.isEmpty()) {
                moDbmsBolLocality = new SDataBolLocality();
                moDbmsBolLocality.read(new String[] { msLocalityCode, msPkStateCode }, statement);
            }
        }
        catch (SQLException e) {
            mnLastDbActionResult = SLibConstants.DB_ACTION_READ_ERROR;
            SLibUtilities.printOutException(this, e);
        }
        catch (Exception e){
            mnLastDbActionResult = SLibConstants.DB_ACTION_READ_ERROR;
            SLibUtilities.printOutException(this, e);
        }
        
        return mnLastDbActionResult;
    }

    @Override
    public int save(Connection connection) {
        String sql;
        ResultSet resultSet;
        
        mnLastDbActionResult = SLibConstants.UNDEFINED;

        try {
            if (mbIsRegistryNew) {
                sql = "SELECT COUNT(*) FROM erp.locs_bol_zip_code WHERE id_zip_code = " + msPkZipCode + " AND id_sta_code = " + msPkStateCode;
                resultSet = connection.createStatement().executeQuery(sql);

                if (resultSet.next()) {
                    mbIsRegistryNew = resultSet.getInt(1) == 0;
                }
            }

            if (mbIsRegistryNew) {
                
                sql = "INSERT INTO erp.locs_bol_zip_code VALUES (" +
                        "'" + msPkZipCode + "', " + 
                        "'" + msPkStateCode + "', " + 
                        "'" + msCountyCode + "', " + 
                        "'" + msLocalityCode + "', " + 
                        (mdCentroidLatitude_n == null ? "NULL" : "" + mdCentroidLatitude_n) + ", " + 
                        (mdCentroidLongitude_n == null ? "NULL" : "" + mdCentroidLongitude_n) + ", " + 
                        (mdInternalPointLatitude_n == null ? "NULL" : "" + mdInternalPointLatitude_n) + ", " + 
                        (mdInternalPointLongitude_n == null ? "NULL" : "" + mdInternalPointLongitude_n) + ", " + 
                        (mbDeleted ? 1 : 0) + ", " + 
                        mnFkUserId + ", " + 
                        "NOW()" + " " + 
                        ")";
            }
            else {

                sql = "UPDATE erp.locs_bol_zip_code SET " +
                        //"id_zip_code='" + msPkZipCode + "', " +
                        //"id_sta_code='" + msPkStateCode + "', " +
                        "county_code = '" + msCountyCode + "', " +
                        "locality_code = '" + msLocalityCode + "', " +
                        "centroid_lat_n = " + (mdCentroidLatitude_n == null ? "NULL" : "" + mdCentroidLatitude_n) + ", " +
                        "centroid_lon_n = " + (mdCentroidLongitude_n == null ? "NULL" : "" + mdCentroidLongitude_n) + ", " +
                        "int_point_lat_n = " + (mdInternalPointLatitude_n == null ? "NULL" : "" + mdInternalPointLatitude_n) + ", " +
                        "int_point_lon_n = " + (mdInternalPointLongitude_n == null ? "NULL" : "" + mdInternalPointLongitude_n) + ", " +
                        "b_del = " + (mbDeleted ? 1 : 0) + ", " +
                        "fid_usr = " + mnFkUserId + ", " +
                        //"ts_usr = " + "NOW()" + " " +
                        msPkZipCode + " AND id_sta_code = " + msPkStateCode;
            }

            connection.createStatement().execute(sql);
            
            mbIsRegistryNew = false;
            mnLastDbActionResult = SLibConstants.DB_ACTION_SAVE_OK;
        }
        catch (java.lang.Exception e) {
            mnLastDbActionResult = SLibConstants.DB_ACTION_SAVE_ERROR;
            SLibUtilities.printOutException(this, e);
        }
        
        return mnLastDbActionResult;
    }

    @Override
    public Date getLastDbUpdate() {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
    }
    
    public static boolean exists(final SClientInterface client, String zipCodeId, String stateCodeId, boolean onlyActive) throws Exception {
        boolean exists = false;
        String sql = "SELECT COUNT(*) "
                + "FROM erp.locs_bol_zip_code "
                + "WHERE id_zip_code = '" + zipCodeId + "' AND id_sta_code = '" + stateCodeId + "' "
                + (onlyActive ? "AND NOT b_del " : "") + ";";
        
        try (ResultSet resultSet = client.getSession().getStatement().executeQuery(sql)) {
            if (resultSet.next()) {
                exists = resultSet.getInt(1) > 0;
            }
        }
        
        return exists;
    }
}
