/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package erp.mloc.data;

import erp.lib.SLibConstants;
import erp.mod.SModConsts;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import sa.gui.util.SUtilConsts;
import sa.lib.SLibUtils;

/**
 *
 * @author Juan Barajas, Sergio Flores
 */
public abstract class SLocUtils {
    
    public static final double EARTH_RADIUS_KM = 6371.0088; // mean Earth's radius in km
    
    /**
     * Check if given country has states.
     * @param statement DBMS statement.
     * @param idCountry Country ID.
     * @return <code>true</code> if country has states, otherwise <code>false</code>.
     * @throws java.sql.SQLException
     */
    public static boolean hasStates(final Statement statement, final int idCountry) throws SQLException {
        boolean hasStates = false;
        
        String sql = "SELECT COUNT(*) "
                + "FROM " + SModConsts.TablesMap.get(SModConsts.LOCU_STA) + " "
                + "WHERE fid_cty = " + idCountry + " AND NOT b_del;";
        
        try (ResultSet resultSet = statement.executeQuery(sql)) {
            if (resultSet.next() && resultSet.getInt(1) > 0) {
                hasStates = true;
            }
        }
        
        return hasStates;
    }
    
    /**
     * Update deprecated state codes with their current version.
     * @param code State code to update.
     * @return 
     */
    public static String updateStateCode(final String code) {
        String updatedCode;
        
        switch (code) {
            case SDataState.CDMX_OBS:
                updatedCode = SDataState.CDMX_NEW;
                break;
            default:
                updatedCode = code;
        }
        
        return updatedCode;
    }
    
    /**
     * Read state by code.
     * @param statement DBMS statement.
     * @param code Required state code.
     * @return The older found state is returned, otherwise <code>null</code>.
     * @throws java.sql.SQLException
     */
    public static SDataState readStateByCode(final Statement statement, final String code) throws SQLException {
        SDataState state = null;
        String sql = "SELECT id_sta FROM erp.locu_sta WHERE sta_code = '" + updateStateCode(code) + "' ORDER BY id_sta LIMIT 1;";
        
        try (ResultSet resultSet = statement.executeQuery(sql)) {
            if (resultSet.next()) {
                state = new SDataState();
                if (state.read(new int[] { resultSet.getInt("id_sta") }, statement) != SLibConstants.DB_ACTION_READ_OK) {
                    state = null;
                }
            }
        }
        
        return state;
    }
    
    /**
     * Read country by code.
     * @param statement DBMS statement.
     * @param code Required country code.
     * @return The older found country is returned, otherwise <code>null</code>.
     * @throws java.sql.SQLException
     */
    public static SDataCountry readCountryByCode(final Statement statement, final String code) throws SQLException {
        SDataCountry country = null;
        String sql = "SELECT id_cty FROM erp.locu_cty WHERE cty_code = '" + code + "' ORDER BY id_cty LIMIT 1;";
        
        try (ResultSet resultSet = statement.executeQuery(sql)) {
            if (resultSet.next()) {
                country = new SDataCountry();
                if (country.read(new int[] { resultSet.getInt("id_cty") }, statement) != SLibConstants.DB_ACTION_READ_OK) {
                    country = null;
                }
            }
        }
        
        return country;
    }
    
    /**
     * Calculate the distance in km between two geographic coordinates (Haversine formula).
     * @param lat1 Latitude of coordinate 1.
     * @param lon1 Longitude of coordinate 1.
     * @param lat2 Latitude of coordinate 2.
     * @param lon2 Longitude of coordinate 1.
     * @return 
     */
    public static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double phi1 = Math.toRadians(lat1);
        double phi2 = Math.toRadians(lat2);
        double dPhi = Math.toRadians(lat2 - lat1);
        double dLambda = Math.toRadians(lon2 - lon1);

        double a = Math.sin(dPhi / 2) * Math.sin(dPhi / 2)
                 + Math.cos(phi1) * Math.cos(phi2)
                 * Math.sin(dLambda / 2) * Math.sin(dLambda / 2);
        return 2 * EARTH_RADIUS_KM * Math.asin(Math.sqrt(a));
    }
    
    /**
     * Update zip code distances in km, both for centroid and internal point distances.
     * @param statement DBMS statement.
     * @param srcZipCode Source zip code.
     * @throws Exception 
     */
    public static void updateZipCodeDistances(final Statement statement, final String srcZipCode) throws Exception {
        try (Statement statementAux = statement.getConnection().createStatement()) {
            int count = 0;
            String sql;
            ResultSet resultSet;

            // delete existing distances for source zip code:
            
            System.out.println("Eliminando las distancias actuales del código postal " + srcZipCode + "...");
            
            sql = "DELETE FROM erp.locu_dist_zip_code "
                    + "WHERE id_zip_code_src = '" + srcZipCode + "';";
            statementAux.execute(sql);

            // count elegible destiny zip codes:
            
            sql = "SELECT COUNT(*) "
                    + "FROM erp.locs_bol_zip_code "
                    + "WHERE NOT b_del AND id_zip_code NOT IN ('" + srcZipCode + "', '" + SDataBolZipCode.DUMMY + "') "
                    + "AND centroid_lat_n IS NOT NULL AND centroid_lon_n IS NOT NULL AND int_point_lat_n IS NOT NULL AND int_point_lon_n IS NOT NULL;";
            resultSet = statementAux.executeQuery(sql);
            
            if (resultSet.next()) {
                count = resultSet.getInt(1);
                
                if (count > 0) {
                    Double srcCentroidLat = null;
                    Double srcCentroidLon = null;
                    Double srcIntPointLat = null;
                    Double srcIntPointLon = null;
                    
                    sql = "SELECT b_del, centroid_lat_n, centroid_lon_n, int_point_lat_n, int_point_lon_n "
                            + "FROM erp.locs_bol_zip_code "
                            + "WHERE id_zip_code = '" + srcZipCode + "';";
                    resultSet = statementAux.executeQuery(sql);
                    if (resultSet.next()) {
                        if (!resultSet.getBoolean("b_del")) {
                            srcCentroidLat = resultSet.getDouble("centroid_lat_n");
                            srcCentroidLon = resultSet.getDouble("centroid_lon_n");
                            srcIntPointLat = resultSet.getDouble("int_point_lat_n");
                            srcIntPointLon = resultSet.getDouble("int_point_lon_n");

                            if (srcCentroidLat != 0 && srcCentroidLon != 0 && srcIntPointLat != 0 && srcIntPointLon != 0) {
                                sql = "INSERT INTO erp.locu_dist_zip_code ("
                                        + "id_zip_code_src, id_zip_code_des, "
                                        + "centroid_distance, int_point_distance, b_del, "
                                        + "fid_usr_new, fid_usr_edit, fid_usr_del, "
                                        + "ts_new, ts_edit, ts_del) "
                                        + "VALUES ("
                                        + "?, ?, "
                                        + "?, ?, 0, "
                                        + SUtilConsts.USR_NA_ID + ", " + SUtilConsts.USR_NA_ID + ", " + SUtilConsts.USR_NA_ID + ", "
                                        + "NOW(), NOW(), NOW());";
                                
                                try (PreparedStatement prepStatement = statement.getConnection().prepareStatement(sql)) {
                                    // update self distance:
                                    
                                    prepStatement.setString(1, srcZipCode);
                                    prepStatement.setString(2, srcZipCode);
                                    prepStatement.setDouble(3, 0);
                                    prepStatement.setDouble(4, 0);
                                    prepStatement.execute();
                                    
                                    // update elegible destiny zip codes:
                                    
                                    int i = 0;
                                    double progress = 1;
                                    System.out.println("Actualizando " + (count == 1 ? "la distancia de un código postal" : "las distancias de " + SLibUtils.DecimalFormatInteger.format(count) + " códigos postales") + "...");
                                    
                                    sql = "SELECT id_zip_code, centroid_lat_n, centroid_lon_n, int_point_lat_n, int_point_lon_n "
                                            + "FROM erp.locs_bol_zip_code "
                                            + "WHERE NOT b_del AND id_zip_code NOT IN ('" + srcZipCode + "', '" + SDataBolZipCode.DUMMY + "') "
                                            + "AND centroid_lat_n IS NOT NULL AND centroid_lon_n IS NOT NULL AND int_point_lat_n IS NOT NULL AND int_point_lon_n IS NOT NULL "
                                            + "ORDER BY id_zip_code;";
                                    resultSet = statementAux.executeQuery(sql);
                                    while (resultSet.next()) {
                                        ++i;
                                        
                                        String desZipCode = resultSet.getString("id_zip_code");
                                        Double desCentroidLat = resultSet.getDouble("centroid_lat_n");
                                        Double desCentroidLon = resultSet.getDouble("centroid_lon_n");
                                        Double desIntPointLat = resultSet.getDouble("int_point_lat_n");
                                        Double desIntPointLon = resultSet.getDouble("int_point_lon_n");

                                        double centroidDistKm = haversineKm(srcCentroidLat, srcCentroidLon, desCentroidLat, desCentroidLon);
                                        double intPointDistKm = haversineKm(srcIntPointLat, srcIntPointLon, desIntPointLat, desIntPointLon);
                                        
                                        prepStatement.setString(1, srcZipCode);
                                        prepStatement.setString(2, desZipCode);
                                        prepStatement.setDouble(3, centroidDistKm);
                                        prepStatement.setDouble(4, intPointDistKm);
                                        prepStatement.execute();
                                        
                                        if (i == 1 || (((int) ((i * 100.0) / count)) > progress)) {
                                            if (i > 1) {
                                                progress = (int) ((i * 100.0) / count);
                                            }
                                            
                                            System.out.println("Registros actualizados: "
                                                    + SLibUtils.DecimalFormatInteger.format(i) + " de "
                                                    + SLibUtils.DecimalFormatInteger.format(count) + " de "
                                                    + "(" + SLibUtils.DecimalFormatPercentage1D.format(progress / 100.0) + ")...");
                                        }
                                    }
                                    
                                    System.out.println(count == 1 ? "¡Se actualizó una distancia!" : "¡Se actualizaron " + SLibUtils.DecimalFormatInteger.format(count) + " distancias!");
                                }
                            }
                            else {
                                throw new Exception("El código postal " + srcZipCode + " no tiene completas sus referencias geográficas.");
                            }
                        }
                        else {
                            throw new Exception("El código postal " + srcZipCode + " está eliminado.");
                        }
                    }
                    else {
                        throw new Exception("No se encotró el código postal " + srcZipCode + ".");
                    }
                }
                else {
                    throw new Exception("No hay códigos postales destino para el código postal " + srcZipCode + ".");
                }
            }
        }
    }
}
