-- Short story publishing: track word count on all ideas.
-- Meaningful for STORY category; zero for other categories.
ALTER TABLE ideas ADD COLUMN word_count INT NOT NULL DEFAULT 0;
