-- ============================================================================
-- مِداد (Midad) — فضاء الحبر والسرد
-- Complete Supabase PostgreSQL Schema, RLS Policies, Triggers & Realtime Setup
-- ============================================================================

-- Extensions
CREATE EXTENSION IF NOT EXISTS "pgcrypto";
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- ----------------------------------------------------------------------------
-- 1. PROFILES (User Identity, Pen Name, Role & Points)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.profiles (
    id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    pen_name TEXT NOT NULL CHECK (char_length(pen_name) BETWEEN 2 AND 40),
    role TEXT NOT NULL DEFAULT 'both' CHECK (role IN ('reader', 'writer', 'both')),
    bio TEXT DEFAULT '',
    avatar_url TEXT,
    preferred_theme TEXT NOT NULL DEFAULT 'system' CHECK (preferred_theme IN ('light', 'dark', 'system')),
    words_written BIGINT NOT NULL DEFAULT 0 CHECK (words_written >= 0),
    chapters_read BIGINT NOT NULL DEFAULT 0 CHECK (chapters_read >= 0),
    points BIGINT NOT NULL DEFAULT 0 CHECK (points >= 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ----------------------------------------------------------------------------
-- 2. NOVELS (Stories, Metadata & Anti-Copy Shield Flag)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.novels (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    author_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    author_name TEXT NOT NULL,
    title TEXT NOT NULL CHECK (char_length(title) BETWEEN 2 AND 120),
    synopsis TEXT NOT NULL DEFAULT '',
    genre TEXT NOT NULL DEFAULT 'أدب',
    cover_key TEXT NOT NULL DEFAULT 'desert_ink',
    published BOOLEAN NOT NULL DEFAULT FALSE,
    anti_copy_protected BOOLEAN NOT NULL DEFAULT FALSE,
    word_count BIGINT NOT NULL DEFAULT 0 CHECK (word_count >= 0),
    chapter_count INT NOT NULL DEFAULT 0 CHECK (chapter_count >= 0),
    likes_count BIGINT NOT NULL DEFAULT 0 CHECK (likes_count >= 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_novels_author ON public.novels(author_id);
CREATE INDEX IF NOT EXISTS idx_novels_published ON public.novels(published, updated_at DESC);

-- ----------------------------------------------------------------------------
-- 3. CHAPTERS (Ordered Novel Content)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.chapters (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    novel_id UUID NOT NULL REFERENCES public.novels(id) ON DELETE CASCADE,
    author_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    chapter_number INT NOT NULL CHECK (chapter_number >= 1),
    title TEXT NOT NULL CHECK (char_length(title) BETWEEN 1 AND 120),
    content TEXT NOT NULL,
    published BOOLEAN NOT NULL DEFAULT FALSE,
    word_count INT NOT NULL DEFAULT 0 CHECK (word_count >= 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (novel_id, chapter_number)
);

CREATE INDEX IF NOT EXISTS idx_chapters_novel ON public.chapters(novel_id, chapter_number);

-- ----------------------------------------------------------------------------
-- 4. READER NOTES (Side Drawer Notebook Linked to Novel & Chapter)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.reader_notes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    novel_id TEXT NOT NULL,
    novel_title TEXT NOT NULL,
    chapter_number INT NOT NULL DEFAULT 1 CHECK (chapter_number >= 1),
    tag TEXT NOT NULL DEFAULT 'نظرية' CHECK (tag IN ('نظرية', 'اقتباس', 'شخصية', 'ملاحظة')),
    content TEXT NOT NULL CHECK (char_length(content) BETWEEN 1 AND 4000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_reader_notes_user ON public.reader_notes(user_id, updated_at DESC);

-- ----------------------------------------------------------------------------
-- 5. WRITER IDEAS (Side Drawer Idea Bank with 1-Tap Chapter Conversion)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.writer_ideas (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    novel_id UUID REFERENCES public.novels(id) ON DELETE SET NULL,
    title TEXT NOT NULL CHECK (char_length(title) BETWEEN 1 AND 120),
    content TEXT NOT NULL CHECK (char_length(content) BETWEEN 1 AND 4000),
    converted BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_writer_ideas_user ON public.writer_ideas(user_id, updated_at DESC);

-- ----------------------------------------------------------------------------
-- 6. READING PROGRESS (Offline-First Synced Bookmarks)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.reading_progress (
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    novel_id UUID NOT NULL REFERENCES public.novels(id) ON DELETE CASCADE,
    current_chapter INT NOT NULL DEFAULT 1,
    scroll_offset FLOAT NOT NULL DEFAULT 0.0,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, novel_id)
);

-- ----------------------------------------------------------------------------
-- 7. COMMUNITIES & REALTIME CHAT MESSAGES
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.communities (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name TEXT NOT NULL CHECK (char_length(name) BETWEEN 2 AND 80),
    description TEXT NOT NULL DEFAULT '',
    category TEXT NOT NULL DEFAULT 'نقاشات',
    creator_id UUID REFERENCES public.profiles(id) ON DELETE SET NULL,
    visibility TEXT NOT NULL DEFAULT 'public' CHECK (visibility IN ('public', 'private')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.community_messages (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    community_id UUID NOT NULL REFERENCES public.communities(id) ON DELETE CASCADE,
    sender_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    sender_name TEXT NOT NULL,
    body TEXT NOT NULL CHECK (char_length(body) BETWEEN 1 AND 1000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_messages_community ON public.community_messages(community_id, created_at ASC);

-- ----------------------------------------------------------------------------
-- 8. LIVE READING TUNER SESSIONS
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.live_tuner_sessions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    host_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    host_name TEXT NOT NULL,
    novel_title TEXT NOT NULL,
    frequency_label TEXT NOT NULL DEFAULT '88.4 FM',
    listeners_count INT NOT NULL DEFAULT 1 CHECK (listeners_count >= 0),
    live_active BOOLEAN NOT NULL DEFAULT TRUE,
    ambient_preset TEXT NOT NULL DEFAULT 'rain',
    started_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ----------------------------------------------------------------------------
-- 9. LEADERBOARD VIEW
-- ----------------------------------------------------------------------------
CREATE OR REPLACE VIEW public.leaderboard_rankings AS
SELECT
    id AS user_id,
    pen_name,
    role,
    words_written,
    chapters_read,
    points,
    RANK() OVER (ORDER BY points DESC, words_written DESC) AS rank_position
FROM public.profiles;

-- ----------------------------------------------------------------------------
-- 10. UPDATED_AT TRIGGER FUNCTION
-- ----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.touch_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_profiles_updated BEFORE UPDATE ON public.profiles
    FOR EACH ROW EXECUTE FUNCTION public.touch_updated_at();
CREATE TRIGGER trg_novels_updated BEFORE UPDATE ON public.novels
    FOR EACH ROW EXECUTE FUNCTION public.touch_updated_at();
CREATE TRIGGER trg_chapters_updated BEFORE UPDATE ON public.chapters
    FOR EACH ROW EXECUTE FUNCTION public.touch_updated_at();
CREATE TRIGGER trg_reader_notes_updated BEFORE UPDATE ON public.reader_notes
    FOR EACH ROW EXECUTE FUNCTION public.touch_updated_at();
CREATE TRIGGER trg_writer_ideas_updated BEFORE UPDATE ON public.writer_ideas
    FOR EACH ROW EXECUTE FUNCTION public.touch_updated_at();

-- ----------------------------------------------------------------------------
-- 11. ROW LEVEL SECURITY (RLS) POLICIES
-- ----------------------------------------------------------------------------
ALTER TABLE public.profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.novels ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.chapters ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.reader_notes ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.writer_ideas ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.reading_progress ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.communities ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.community_messages ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.live_tuner_sessions ENABLE ROW LEVEL SECURITY;

-- Profiles: own full access, public read of non-sensitive fields via view/select
CREATE POLICY "Users can read own profile" ON public.profiles
    FOR SELECT USING (auth.uid() = id);
CREATE POLICY "Users can insert own profile" ON public.profiles
    FOR INSERT WITH CHECK (auth.uid() = id);
CREATE POLICY "Users can update own profile" ON public.profiles
    FOR UPDATE USING (auth.uid() = id) WITH CHECK (auth.uid() = id);

-- Novels: published readable by all authenticated users, drafts only by author
CREATE POLICY "Read published or own novels" ON public.novels
    FOR SELECT USING (published = TRUE OR auth.uid() = author_id);
CREATE POLICY "Insert own novels" ON public.novels
    FOR INSERT WITH CHECK (auth.uid() = author_id);
CREATE POLICY "Update own novels" ON public.novels
    FOR UPDATE USING (auth.uid() = author_id) WITH CHECK (auth.uid() = author_id);
CREATE POLICY "Delete own novels" ON public.novels
    FOR DELETE USING (auth.uid() = author_id);

-- Chapters: published readable, drafts only by author
CREATE POLICY "Read published or own chapters" ON public.chapters
    FOR SELECT USING (published = TRUE OR auth.uid() = author_id);
CREATE POLICY "Manage own chapters" ON public.chapters
    FOR ALL USING (auth.uid() = author_id) WITH CHECK (auth.uid() = author_id);

-- Reader Notes & Writer Ideas: strictly owner-isolated
CREATE POLICY "Manage own reader notes" ON public.reader_notes
    FOR ALL USING (auth.uid() = user_id) WITH CHECK (auth.uid() = user_id);
CREATE POLICY "Manage own writer ideas" ON public.writer_ideas
    FOR ALL USING (auth.uid() = user_id) WITH CHECK (auth.uid() = user_id);
CREATE POLICY "Manage own reading progress" ON public.reading_progress
    FOR ALL USING (auth.uid() = user_id) WITH CHECK (auth.uid() = user_id);

-- Communities & Messages
CREATE POLICY "Read public communities" ON public.communities
    FOR SELECT USING (visibility = 'public' OR auth.uid() = creator_id);
CREATE POLICY "Create community" ON public.communities
    FOR INSERT WITH CHECK (auth.uid() = creator_id);

CREATE POLICY "Read public community messages" ON public.community_messages
    FOR SELECT USING (
        EXISTS (
            SELECT 1 FROM public.communities c
            WHERE c.id = community_id AND c.visibility = 'public'
        )
    );
CREATE POLICY "Send message as self" ON public.community_messages
    FOR INSERT WITH CHECK (auth.uid() = sender_id);
CREATE POLICY "Delete own message" ON public.community_messages
    FOR DELETE USING (auth.uid() = sender_id);

-- Live Tuner Sessions
CREATE POLICY "Read active live tuner sessions" ON public.live_tuner_sessions
    FOR SELECT USING (live_active = TRUE OR auth.uid() = host_id);
CREATE POLICY "Manage own live tuner sessions" ON public.live_tuner_sessions
    FOR ALL USING (auth.uid() = host_id) WITH CHECK (auth.uid() = host_id);

-- Enable Realtime on community_messages and live_tuner_sessions
ALTER PUBLICATION supabase_realtime ADD TABLE public.community_messages;
ALTER PUBLICATION supabase_realtime ADD TABLE public.live_tuner_sessions;
