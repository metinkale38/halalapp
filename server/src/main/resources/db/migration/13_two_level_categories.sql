-- Ensure no products are stored on first-level categories.

INSERT INTO public.categories (id, name, parent_id, hidden, description) VALUES
    ('weitere-lebensmittel', 'Weitere Lebensmittel', NULL, false, 'Lebensmittel, die sich keiner anderen Hauptkategorie zuordnen lassen.'),
    ('vegetarische-alternativen', 'Vegetarische Alternativen', NULL, false, 'Pflanzliche Fleisch- und Wurstalternativen.'),
    ('sport-und-gesundheit', 'Sport & Gesundheit', NULL, false, 'Sportnahrung, Proteinprodukte und Nahrungsergänzungsmittel.')
ON CONFLICT (id) DO UPDATE SET description = EXCLUDED.description;

UPDATE public.categories
SET parent_id = 'weitere-lebensmittel'
WHERE id = 'sonstiges';

UPDATE public.categories
SET parent_id = 'vegetarische-alternativen'
WHERE id = 'fleischalternativen';

UPDATE public.categories
SET parent_id = 'sport-und-gesundheit'
WHERE id = 'sportnahrung-supplements';

-- New top-level groups have no products by construction.
