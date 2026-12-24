package ru.dbocharov.assessment.mapper;

public interface Mapper <F,T>{
    T map(F from);
}
