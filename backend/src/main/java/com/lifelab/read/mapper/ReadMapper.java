package com.lifelab.read.mapper;

import com.lifelab.read.dto.BookResponse;
import com.lifelab.read.dto.BookSummary;
import com.lifelab.read.dto.LinkResponse;
import com.lifelab.read.dto.NoteResponse;
import com.lifelab.read.entity.Book;
import com.lifelab.read.entity.ReadingNote;
import com.lifelab.read.entity.SavedLink;
import com.lifelab.storage.dto.FileUrls;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(imports = { FileUrls.class, com.lifelab.read.service.BookProgress.class, com.lifelab.read.service.LinkHosts.class })
public interface ReadMapper {

    @Mapping(target = "progressPercent", expression = "java(BookProgress.percent(book.getCurrentPage(), book.getTotalPages()))")
    @Mapping(target = "coverUrl", expression = "java(FileUrls.of(book.getCoverFileId()))")
    BookSummary toSummary(Book book);

    @Mapping(target = "progressPercent", expression = "java(BookProgress.percent(book.getCurrentPage(), book.getTotalPages()))")
    @Mapping(target = "coverUrl", expression = "java(FileUrls.of(book.getCoverFileId()))")
    BookResponse toResponse(Book book);

    NoteResponse toResponse(ReadingNote note);

    @Mapping(target = "host", expression = "java(LinkHosts.of(link.getUrl()))")
    LinkResponse toResponse(SavedLink link);

    default Integer rating(Short rating) {
        return rating == null ? null : rating.intValue();
    }
}
