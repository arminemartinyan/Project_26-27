-- Illustrative demo values (NOT real market data)
INSERT INTO category VALUES (1,'Fresh produce',NULL),(2,'Vegetables',1),(3,'Fruits',1),(4,'Root vegetables',2),(5,'Stone fruits',3);
INSERT INTO commodity VALUES
 (1,'Tomato',2,400,10),(2,'Cucumber',2,350,8),(3,'Potato',4,200,90),(4,'Apricot',5,700,6),(5,'Peach',5,600,7);
INSERT INTO volume_tier (category_id,min_kg,discount_pct) VALUES
 (1,0,0),(1,500,5),(1,1000,10),(1,2000,15),
 (4,0,0),(4,1000,6),(4,3000,12);
INSERT INTO season_factor (category_id,month,factor) VALUES
 (1,12,1.100),(1,1,1.150),(1,2,1.150),(1,3,1.100),
 (2,7,0.850),(2,8,0.850),(2,12,1.300),(2,1,1.350),
 (5,6,1.100),(5,7,0.950);
INSERT INTO freshness_point (category_id,remaining_fraction,factor) VALUES
 (1,0.000,0.500),(1,0.500,0.850),(1,0.800,1.000),(1,1.000,1.000);
INSERT INTO supplier (name,region) VALUES ('Demo Farm A','Ararat'),('Demo Farm B','Armavir'),('Demo Farm C','Aragatsotn');
INSERT INTO buyer (name,balance) VALUES ('Demo Restaurant Chain',500000);
