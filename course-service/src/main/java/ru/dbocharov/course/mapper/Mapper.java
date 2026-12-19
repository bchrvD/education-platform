package ru.dbocharov.course.mapper;

public interface Mapper <F, T> {
    T map(F from);
}
