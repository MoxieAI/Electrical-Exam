# Chrome Keys word list: sources and licenses

`en.txt` is Chrome Keys' English word list: about 60,000 words, most common first, each with
its frequency (Zipf scale × 10). Words marked `!` are never suggested or used to correct.
It is an adapted database, shared under the same license as its main source:
**Creative Commons Attribution-ShareAlike 4.0** (<https://creativecommons.org/licenses/by-sa/4.0/>).

Built from:

- **wordfreq** by Robyn Speer (<https://github.com/rspeer/wordfreq>), version 3.1.1: the words
  and their frequencies. Its data is shared under CC BY-SA 4.0 and draws on:
  - Google Books Ngrams (<http://books.google.com/ngrams>) and Google Books Syntactic Ngrams;
  - the Leeds Internet Corpus (University of Leeds Centre for Translation Studies);
  - Wikipedia (<http://www.wikipedia.org>);
  - ParaCrawl (<https://paracrawl.eu>);
  - OPUS OpenSubtitles 2018, from the OpenSubtitles project (<http://www.opensubtitles.org/>);
  - the SUBTLEX word lists by Marc Brysbaert et al., which are freely available
    (<http://crr.ugent.be/programs-data/subtitle-frequencies>);
  - word statistics from the Twitter streaming API.
- **SCOWL / the hunspell en_US dictionary** (Copyright 2000-2018 Kevin Atkinson and others;
  <http://wordlist.aspell.net/>), via LibreOffice's dictionaries: which words are real, and
  their capitals (Monday, London, I'm).
- **List of Dirty, Naughty, Obscene, and Otherwise Bad Words** (Shutterstock, CC BY 4.0;
  <https://github.com/LDNOOBW/List-of-Dirty-Naughty-Obscene-and-Otherwise-Bad-Words>): which
  words are marked `!`.

Changes: kept words of letters and one apostrophe, dropped common misspellings of much more
common words and missing-apostrophe forms (so they get corrected), applied capitals, marked
offensive words, cut to the 60,000 most common.

# `ways.txt`: other ways to say a word

`ways.txt` gives other ways to say about 1,200 words, everyday ways first and then fancier
ones: `word<TAB>everyday,ways<TAB>fancier,ways`.

- About 300 everyday words (hello, thanks, good, happy, love…) are written by hand for
  Chrome Keys.
- The rest come from **WordNet 3.0**: describing words and adverbs in their main use, the
  words that share their meaning and, for describing words, those WordNet calls similar;
  kept to single words in `en.txt` that are common enough to know, and never words about who
  people are, their bodies or beliefs.

WordNet 3.0 Copyright 2006 by Princeton University. All rights reserved.

THIS SOFTWARE AND DATABASE IS PROVIDED "AS IS" AND PRINCETON UNIVERSITY MAKES NO
REPRESENTATIONS OR WARRANTIES, EXPRESS OR IMPLIED. BY WAY OF EXAMPLE, BUT NOT LIMITATION,
PRINCETON UNIVERSITY MAKES NO REPRESENTATIONS OR WARRANTIES OF MERCHANTABILITY OR FITNESS FOR
ANY PARTICULAR PURPOSE OR THAT THE USE OF THE LICENSED SOFTWARE, DATABASE OR DOCUMENTATION
WILL NOT INFRINGE ANY THIRD PARTY PATENTS, COPYRIGHTS, TRADEMARKS OR OTHER RIGHTS.

The name of Princeton University or Princeton may not be used in advertising or publicity
pertaining to distribution of the software and/or database. Title to copyright in this
software, database and any associated documentation shall at all times remain with Princeton
University and LICENSEE agrees to preserve same.

WordNet: <https://wordnet.princeton.edu/>. Permission to use, copy, modify and distribute
WordNet for any purpose and without fee or royalty is granted under its license, provided the
notice above appears on all copies.
