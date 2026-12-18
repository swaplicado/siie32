/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package erp.cli;

import erp.SParamsApp;
import erp.mloc.data.SLocUtils;
import sa.lib.SLibUtils;
import sa.lib.db.SDbConsts;
import sa.lib.db.SDbDatabase;

/**
 * CLI Utility to update table of zip code distances from a given zip code in Mexico.
 * @author Sergio Flores
 */
public class SCliUpdateZipCodeDistances {

    /**
     * @param args the command line arguments
     */
    public static void main(String[] args) {
        try {
            if (args == null || args.length != 1) {
                throw new Exception("Se requiere 1 parámetro: código postal origen.");
            }
            else {
                SParamsApp paramsApp = new SParamsApp();

                if (!paramsApp.read()) {
                    throw new Exception(erp.SClient.ERR_PARAMS_APP_READING);
                }
                
                SDbDatabase dbErp = new SDbDatabase(SDbConsts.DBMS_MYSQL);
                
                System.out.println("Conecting to SIIE DB in " + paramsApp.getDatabaseHostClt() + ":" + paramsApp.getDatabasePortClt() + "...");
                
                int result = dbErp.connect(paramsApp.getDatabaseHostClt(), paramsApp.getDatabasePortClt(), 
                        paramsApp.getDatabaseName(), paramsApp.getDatabaseUser(), paramsApp.getDatabasePswd());

                if (result != SDbConsts.CONNECTION_OK) {
                    throw new Exception(SDbConsts.ERR_MSG_DB_CONNECTION);
                }
                
                SLocUtils.updateZipCodeDistances(dbErp.getConnection().createStatement(), args[0]);
                
                dbErp.disconnect();
            }
        }
        catch (Exception e) {
            SLibUtils.printException("main()", e);
        }
    }
}
