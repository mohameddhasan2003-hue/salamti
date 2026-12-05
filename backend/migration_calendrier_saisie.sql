-- Salamti : le médecin saisit lui-même ses créneaux (date + heure début + heure fin)
-- À exécuter UNE SEULE FOIS dans MySQL (base salamti), puis redémarrer le backend.
USE salamti;

-- Les anciens horaires "par jour de semaine" n'ont plus de sens : on les vide.
DELETE FROM disponibilite;

ALTER TABLE disponibilite
  ADD COLUMN date_dispo DATE NOT NULL AFTER medecin_id,
  MODIFY COLUMN jour ENUM('LUNDI','MARDI','MERCREDI','JEUDI','VENDREDI','SAMEDI','DIMANCHE') NULL,
  ADD INDEX idx_dispo_medecin_date (medecin_id, date_dispo);
