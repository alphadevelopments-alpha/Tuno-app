-- Run this once in your Supabase Dashboard -> SQL Editor to set up Tuno Cloud Storage & Database

-- 1. Create public media storage bucket for songs & posters
insert into storage.buckets (id, name, public)
values ('tuno-media', 'tuno-media', true)
on conflict (id) do nothing;

-- 2. Storage policies for public streaming and app uploads
drop policy if exists "Tuno public media read" on storage.objects;
create policy "Tuno public media read"
  on storage.objects for select
  using (bucket_id = 'tuno-media');

drop policy if exists "Tuno media upload" on storage.objects;
create policy "Tuno media upload"
  on storage.objects for insert
  with check (bucket_id = 'tuno-media');

drop policy if exists "Tuno media delete" on storage.objects;
create policy "Tuno media delete"
  on storage.objects for delete
  using (bucket_id = 'tuno-media');

-- 3. Create Albums table
create table if not exists public.tuno_albums (
  id uuid primary key default gen_random_uuid(),
  title text not null,
  cover_url text not null default '',
  movie_title text not null default '',
  music_director text not null default '',
  created_at bigint not null default (extract(epoch from now()) * 1000)::bigint
);

-- 4. Create Songs table
create table if not exists public.tuno_songs (
  id uuid primary key default gen_random_uuid(),
  album_cloud_id uuid references public.tuno_albums(id) on delete set null,
  album_title text not null default '',
  movie_title text not null default '',
  song_title text not null,
  actor_name text not null default '',
  actress_name text not null default '',
  music_director text not null default '',
  singer_name text not null default '',
  language text not null default '',
  genre text not null default '',
  release_year text not null default '',
  track_type text not null default 'Normal Song',
  duration_text text not null default '03:30',
  duration_ms bigint not null default 210000,
  audio_url text not null,
  poster_url text not null default '',
  created_at bigint not null default (extract(epoch from now()) * 1000)::bigint
);

-- Safe upgrade for existing tuno_songs tables
alter table public.tuno_songs add column if not exists language text not null default '';
alter table public.tuno_songs add column if not exists genre text not null default '';
alter table public.tuno_songs add column if not exists release_year text not null default '';
alter table public.tuno_songs add column if not exists track_type text not null default 'Normal Song';

-- 5. Enable Row Level Security with catalog read/write policies
alter table public.tuno_albums enable row level security;
alter table public.tuno_songs enable row level security;

drop policy if exists "Tuno albums read" on public.tuno_albums;
create policy "Tuno albums read" on public.tuno_albums for select using (true);

drop policy if exists "Tuno albums insert" on public.tuno_albums;
create policy "Tuno albums insert" on public.tuno_albums for insert with check (true);

drop policy if exists "Tuno albums delete" on public.tuno_albums;
create policy "Tuno albums delete" on public.tuno_albums for delete using (true);

drop policy if exists "Tuno songs read" on public.tuno_songs;
create policy "Tuno songs read" on public.tuno_songs for select using (true);

drop policy if exists "Tuno songs insert" on public.tuno_songs;
create policy "Tuno songs insert" on public.tuno_songs for insert with check (true);

drop policy if exists "Tuno songs delete" on public.tuno_songs;
create policy "Tuno songs delete" on public.tuno_songs for delete using (true);
