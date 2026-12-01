package dao;

import java.sql.SQLException;

public interface AvisDaoInterface {
    boolean enregistrer(int reservation,int note,String commentaire) throws SQLException;
}
