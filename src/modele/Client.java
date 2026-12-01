package modele;

public record Client(int id, String nom, String prenom, String email, String telephone) {
    @Override public String toString() { return prenom + " " + nom + " (#" + id + ")"; }
}
