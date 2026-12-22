-- ============================================================================
-- Helix Genomic Intelligence — Supabase PostgreSQL Schema & Seed Script
-- Project URL: https://qgclpcrjcwzdircjubev.supabase.co
-- Run this entire script in: Supabase Dashboard -> SQL Editor -> New Query
-- ============================================================================

-- 1. Extensions
CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- 2. User Profiles (linked 1:1 with Supabase Auth auth.users)
CREATE TABLE IF NOT EXISTS public.profiles (
    id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    full_name TEXT NOT NULL DEFAULT 'Helix Researcher',
    email TEXT NOT NULL DEFAULT '',
    organization TEXT NOT NULL DEFAULT 'Genomics lab',
    role TEXT NOT NULL DEFAULT 'Researcher',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 3. Reference Variant Library (disorders)
CREATE TABLE IF NOT EXISTS public.disorders (
    id TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    gene TEXT NOT NULL,
    locus TEXT NOT NULL,
    pattern TEXT NOT NULL,
    example_sequence TEXT NOT NULL,
    accent TEXT NOT NULL,
    tint TEXT NOT NULL,
    label TEXT NOT NULL,
    icon_letter TEXT NOT NULL,
    mutation TEXT NOT NULL,
    precision TEXT NOT NULL,
    stability TEXT NOT NULL,
    risk TEXT NOT NULL,
    status TEXT NOT NULL,
    summary TEXT NOT NULL,
    sort_order INTEGER NOT NULL DEFAULT 0
);

-- 4. Curated Research Notes
CREATE TABLE IF NOT EXISTS public.research_notes (
    id SERIAL PRIMARY KEY,
    index_label TEXT NOT NULL UNIQUE,
    title TEXT NOT NULL,
    body TEXT NOT NULL
);

-- 5. User Genomic Analyses History
CREATE TABLE IF NOT EXISTS public.analyses (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    disorder_id TEXT NOT NULL,
    disorder_name TEXT NOT NULL,
    gene TEXT NOT NULL,
    locus TEXT NOT NULL,
    variant_class TEXT NOT NULL,
    pattern TEXT NOT NULL DEFAULT '',
    mutation TEXT NOT NULL,
    precision TEXT NOT NULL,
    stability TEXT NOT NULL,
    risk TEXT NOT NULL,
    status TEXT NOT NULL,
    is_variant BOOLEAN NOT NULL DEFAULT FALSE,
    is_match BOOLEAN NOT NULL DEFAULT FALSE,
    match_start INTEGER NOT NULL DEFAULT -1,
    match_end INTEGER NOT NULL DEFAULT -1,
    target_condition TEXT NOT NULL DEFAULT 'auto',
    sequence TEXT NOT NULL,
    base_count INTEGER NOT NULL,
    accent TEXT NOT NULL DEFAULT '#728095',
    tint TEXT NOT NULL DEFAULT '#edf1f3',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 6. Indexes
CREATE INDEX IF NOT EXISTS idx_disorders_sort ON public.disorders (sort_order ASC);
CREATE INDEX IF NOT EXISTS idx_analyses_user_created ON public.analyses (user_id, created_at DESC);

-- 7. Trigger: auto-update updated_at on profiles
CREATE OR REPLACE FUNCTION public.set_updated_at()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_profiles_updated_at ON public.profiles;
CREATE TRIGGER trg_profiles_updated_at
    BEFORE UPDATE ON public.profiles
    FOR EACH ROW
    EXECUTE FUNCTION public.set_updated_at();

-- 8. Trigger: auto-create profile row when a new user registers via Supabase Auth
CREATE OR REPLACE FUNCTION public.handle_new_user()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    INSERT INTO public.profiles (id, full_name, email, organization, role)
    VALUES (
        NEW.id,
        COALESCE(NULLIF(TRIM(NEW.raw_user_meta_data ->> 'full_name'), ''), split_part(COALESCE(NEW.email, 'user'), '@', 1)),
        COALESCE(NEW.email, ''),
        COALESCE(NULLIF(TRIM(NEW.raw_user_meta_data ->> 'organization'), ''), 'Genomics lab'),
        COALESCE(NULLIF(TRIM(NEW.raw_user_meta_data ->> 'role'), ''), 'Researcher')
    )
    ON CONFLICT (id) DO UPDATE SET
        email = EXCLUDED.email;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS on_auth_user_created ON auth.users;
CREATE TRIGGER on_auth_user_created
    AFTER INSERT ON auth.users
    FOR EACH ROW
    EXECUTE FUNCTION public.handle_new_user();

-- 9. Grants & Row Level Security (RLS)
GRANT USAGE ON SCHEMA public TO anon, authenticated;

-- Reference tables: read-only for both anon and signed-in users
GRANT SELECT ON public.disorders TO anon, authenticated;
GRANT SELECT ON public.research_notes TO anon, authenticated;

-- User tables: authenticated users only (enforced further by RLS policies below)
GRANT SELECT, INSERT, UPDATE ON public.profiles TO authenticated;
GRANT SELECT, INSERT, DELETE ON public.analyses TO authenticated;
GRANT USAGE, SELECT ON SEQUENCE public.analyses_id_seq TO authenticated;
GRANT USAGE, SELECT ON SEQUENCE public.research_notes_id_seq TO anon, authenticated;

ALTER TABLE public.profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.disorders ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.research_notes ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.analyses ENABLE ROW LEVEL SECURITY;

-- Profiles: users can view/insert/update only their own profile
DROP POLICY IF EXISTS "Users can view own profile" ON public.profiles;
CREATE POLICY "Users can view own profile"
    ON public.profiles FOR SELECT
    USING (auth.uid() = id);

DROP POLICY IF EXISTS "Users can insert own profile" ON public.profiles;
CREATE POLICY "Users can insert own profile"
    ON public.profiles FOR INSERT
    WITH CHECK (auth.uid() = id);

DROP POLICY IF EXISTS "Users can update own profile" ON public.profiles;
CREATE POLICY "Users can update own profile"
    ON public.profiles FOR UPDATE
    USING (auth.uid() = id)
    WITH CHECK (auth.uid() = id);

-- Disorders & Research notes: read-only reference data for everyone
DROP POLICY IF EXISTS "Public read disorders" ON public.disorders;
CREATE POLICY "Public read disorders"
    ON public.disorders FOR SELECT
    USING (true);

DROP POLICY IF EXISTS "Public read research notes" ON public.research_notes;
CREATE POLICY "Public read research notes"
    ON public.research_notes FOR SELECT
    USING (true);

-- Analyses: users can view/create/delete only their own analyses
DROP POLICY IF EXISTS "Users can view own analyses" ON public.analyses;
CREATE POLICY "Users can view own analyses"
    ON public.analyses FOR SELECT
    USING (auth.uid() = user_id);

DROP POLICY IF EXISTS "Users can create own analyses" ON public.analyses;
CREATE POLICY "Users can create own analyses"
    ON public.analyses FOR INSERT
    WITH CHECK (auth.uid() = user_id);

DROP POLICY IF EXISTS "Users can delete own analyses" ON public.analyses;
CREATE POLICY "Users can delete own analyses"
    ON public.analyses FOR DELETE
    USING (auth.uid() = user_id);

-- 10. RPC helper: Workspace overview counts + recent analyses (respects RLS)
CREATE OR REPLACE FUNCTION public.get_overview()
RETURNS JSON
LANGUAGE sql
SECURITY INVOKER
SET search_path = public
AS $$
    SELECT json_build_object(
        'total_analyses', (SELECT COUNT(*) FROM public.analyses WHERE user_id = auth.uid()),
        'variants_detected', (SELECT COUNT(*) FROM public.analyses WHERE user_id = auth.uid() AND is_match = TRUE AND is_variant = TRUE),
        'healthy_matches', (SELECT COUNT(*) FROM public.analyses WHERE user_id = auth.uid() AND is_match = TRUE AND disorder_id = 'healthy'),
        'unmatched_count', (SELECT COUNT(*) FROM public.analyses WHERE user_id = auth.uid() AND is_match = FALSE),
        'recent_analyses', COALESCE(
            (SELECT json_agg(row_to_json(t))
             FROM (
                 SELECT *
                 FROM public.analyses
                 WHERE user_id = auth.uid()
                 ORDER BY created_at DESC, id DESC
                 LIMIT 6
             ) t),
            '[]'::json
        )
    );
$$;

GRANT EXECUTE ON FUNCTION public.get_overview() TO authenticated;

-- Reload PostgREST schema & privilege cache
NOTIFY pgrst, 'reload schema';

-- 11. Seed Reference Variant Library
INSERT INTO public.disorders (
    id, name, gene, locus, pattern, example_sequence, accent, tint,
    label, icon_letter, mutation, precision, stability, risk, status,
    summary, sort_order
) VALUES
(
    'healthy', 'Healthy variant', 'HBB', 'Chr 11', 'CCTGAGGAGA',
    'GCTACTCCTGAGGAGAACTCTGTGGAGGCTAAGGCTAAC', '#4e9a86', '#edf6f3',
    'Reference', 'H', 'No pathogenic motif', '99%', '99%', 'Very low', 'Reference match',
    'Matches the wild-type beta-globin coding motif on chromosome 11.', 0
),
(
    'sickle', 'Sickle cell', 'HBB', 'Chr 11', 'CCTGTGGAGA',
    'GCTACTCCTGTGGAGAACTCTGTGGAGGCTAAGGCTAAC', '#c56c63', '#f8eeee',
    'Missense', 'S', 'HBB missense change (A→T)', '91%', '88%', 'Low', 'Variant detected',
    'Single nucleotide substitution replacing glutamic acid with valine in beta-globin.', 1
),
(
    'thalassemia', 'Beta thalassemia', 'HBB', 'Chr 11', 'GTTGATGGT',
    'GTTGATGGTAGTCTACGAACTGCTACGATGGGCTA', '#c99543', '#f7f1e7',
    'Frameshift', 'β', 'Beta-globin variant', '89%', '85%', 'Moderate', 'Variant detected',
    'Disruptive HBB frameshift motif affecting hemoglobin beta-chain synthesis.', 2
),
(
    'cf', 'Cystic fibrosis', 'CFTR', 'Chr 7', 'TTTGGTGTTTCCTATGAT',
    'GCACTTTTGGTGTTTCCTATGATGAATATAGATAC', '#7464d8', '#f0eef9',
    'Deletion', 'C', 'CFTR sequence variant', '87%', '84%', 'Moderate', 'Variant detected',
    'CFTR channel sequence variant associated with impaired chloride transport.', 3
),
(
    'dmd', 'Duchenne MD', 'DMD', 'X chromosome', 'ATGGATCCGATGGTTACT',
    'GACTATGGATCCGATGGTTACTAGAGTCTTACG', '#567ba8', '#edf2f7',
    'Exon variant', 'D', 'DMD exon variant', '86%', '82%', 'Moderate', 'Variant detected',
    'Exonic motif alteration in the dystrophin gene on the X chromosome.', 4
)
ON CONFLICT (id) DO UPDATE SET
    name = EXCLUDED.name,
    gene = EXCLUDED.gene,
    locus = EXCLUDED.locus,
    pattern = EXCLUDED.pattern,
    example_sequence = EXCLUDED.example_sequence,
    accent = EXCLUDED.accent,
    tint = EXCLUDED.tint,
    label = EXCLUDED.label,
    icon_letter = EXCLUDED.icon_letter,
    mutation = EXCLUDED.mutation,
    precision = EXCLUDED.precision,
    stability = EXCLUDED.stability,
    risk = EXCLUDED.risk,
    status = EXCLUDED.status,
    summary = EXCLUDED.summary,
    sort_order = EXCLUDED.sort_order;

-- 12. Seed Research Notes
INSERT INTO public.research_notes (index_label, title, body) VALUES
('01', 'Clinical context', 'Genetic interpretation requires clinical validation and should never replace diagnosis by a qualified professional.'),
('02', 'Editing constraints', 'Off-target activity, delivery efficiency, mosaicism, and long-term stability remain active research areas.'),
('03', 'Data integrity', 'Use representative, validated samples and retain provenance for every sequence entered into a workspace.')
ON CONFLICT (index_label) DO UPDATE SET
    title = EXCLUDED.title,
    body = EXCLUDED.body;
