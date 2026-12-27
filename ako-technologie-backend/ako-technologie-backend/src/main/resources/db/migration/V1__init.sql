CREATE TABLE services (
  key       VARCHAR(20) PRIMARY KEY,
  label_fr  VARCHAR(120) NOT NULL,
  label_ar  VARCHAR(120) NOT NULL
);

CREATE TABLE devis (
  id             BIGSERIAL PRIMARY KEY,
  prenom         VARCHAR(80)  NOT NULL,
  nom            VARCHAR(80)  NOT NULL,
  email          VARCHAR(160) NOT NULL,
  entreprise     VARCHAR(120),
  localisation   VARCHAR(120) NOT NULL,
  description    TEXT         NOT NULL CHECK (char_length(description) <= 2000),
  niveau_urgence VARCHAR(10)  NOT NULL
                 CHECK (niveau_urgence IN ('faible','normale','elevee','critique')),
  lang           VARCHAR(2)   NOT NULL DEFAULT 'fr' CHECK (lang IN ('fr','ar')),
  status         VARCHAR(12)  NOT NULL DEFAULT 'new'
                 CHECK (status IN ('new','in_progress','quoted','closed','spam')),
  email_status   VARCHAR(10)  NOT NULL DEFAULT 'pending'
                 CHECK (email_status IN ('pending','sent','failed')),
  ip_hash        VARCHAR(64),
  created_at     TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE devis_service (
  devis_id    BIGINT      NOT NULL REFERENCES devis(id) ON DELETE CASCADE,
  service_key VARCHAR(20) NOT NULL REFERENCES services(key),
  PRIMARY KEY (devis_id, service_key)
);

CREATE INDEX idx_devis_created ON devis(created_at DESC);
CREATE INDEX idx_devis_status  ON devis(status);

INSERT INTO services (key, label_fr, label_ar) VALUES
 ('service1', 'Automatisation des systèmes', 'أتمتة الأنظمة'),
 ('service2', 'Électricité industrielle',    'الكهرباء الصناعية'),
 ('service3', 'Chaudronnerie générale',      'التشكيل المعدني الصناعي'),
 ('service4', 'Réseaux industriels',         'الشبكات الصناعية'),
 ('service5', 'Maintenance préventive',      'الصيانة الوقائية'),
 ('service6', 'Formation technique',         'التدريب التقني'),
 ('service7', 'Étude de projet',             'دراسة المشروع'),
 ('service8', 'Gestion énergétique',         'إدارة الطاقة'),
 ('service9', 'Traitement des eaux',         'معالجة المياه'),
 ('service10','Climatisation industrielle',  'تكييف صناعي');