USE campusfind;
GO

INSERT INTO dbo.CATEGORIES (category_name, description)
SELECT seed.category_name, seed.description
FROM (VALUES
    ('Electronics', 'Phones, computers, chargers, and other electronic devices'),
    ('Documents', 'Identification cards, books, papers, and certificates'),
    ('Bags', 'Backpacks, purses, wallets, and luggage'),
    ('Keys', 'Keys and key rings'),
    ('Clothing', 'Clothing, shoes, and accessories'),
    ('Other', 'Items that do not fit another category')
) AS seed(category_name, description)
WHERE NOT EXISTS (
    SELECT 1
    FROM dbo.CATEGORIES AS existing
    WHERE existing.category_name = seed.category_name
);