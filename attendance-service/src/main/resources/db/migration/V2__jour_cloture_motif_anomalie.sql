-- Cause d'un jour en anomalie ou incomplet (affichée dans l'écran Présence et le calendrier)
ALTER TABLE jours_cloture ADD COLUMN motif_anomalie VARCHAR(40);
