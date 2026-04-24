-- Non-CONTENT ideas should not have meaningful genres.
-- Reset any BUSINESS/PRODUCT/CREATIVE ideas that were accidentally saved with DRAMA
-- (the default genre value when the genre field was hidden in the form).
UPDATE ideas
SET genre = 'OTHER'
WHERE category IN ('BUSINESS', 'PRODUCT', 'CREATIVE')
  AND genre = 'DRAMA';
